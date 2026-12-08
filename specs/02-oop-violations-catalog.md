# 02. Catálogo de Violaciones a los Pilares de la POO

## Objetivo

El sistema **debe cumplir funcionalmente** todos los requisitos, reglas (`R1–R6`), cálculos y escenarios (`E1–E13`) de [README.md](../README.md), pero implementado en `apps/backend` **violando deliberadamente los 4 pilares de la Programación Orientada a Objetos**.

Cada violación se etiquetará en el código con comentarios explícitos (`// [VIOLACION-POO: <PILAR>] ...`) para facilitar su trazabilidad en la presentación y en el análisis de mantenimiento.

---

## Mapa de Violaciones por Pilar

### 1. Violación del Encapsulamiento (`ENCAPSULAMIENTO`)

**Qué deberíamos hacer en buena POO:** atributos `private`, constructores que validen invariantes y métodos de dominio (`prestar()`, `devolver()`, `sancionar()`, `habilitarSiSinMultas()`) que impidan estados inválidos.

**Cómo lo violaremos en el POC:**
- **Campos `public` mutables en todas las entidades** (`Sede`, `Persona`, `Insumo`, `Prestamo`, `Multa`, `Operacion`):
  - `persona.sancionada`, `persona.prestamosActivos` (lista pública mutable), `persona.tipo`.
  - `insumo.estado`, `insumo.tipo`, `insumo.sedeId`.
  - `prestamo.estado`, `prestamo.fechaLimite`, `prestamo.fechaDevolucion`.
  - `multa.estado`, `multa.monto`.
- **Mutación directa desde capas externas:** `BibliotecaService` (y cualquier consumidor externo con acceso al repositorio o a las entidades devueltas) modifica directamente `insumo.estado = "PRESTADO"`, `persona.prestamosActivos.add(...)` o `persona.sancionada = true` sin ningún método que proteja las invariantes.
- **Evidencia demostrable:** una prueba unitaria (`ViolacionesPooEvidenciaTest`) demostrará cómo cualquier pieza de código puede:
  - Marcar una `Persona` como `sancionada = false` aunque siga teniendo multas `PENDIENTE` (rompiendo el ciclo de estado de `Persona`).
  - Prestar un `Insumo` cambiando `insumo.estado = "PRESTADO"` sin crear registro de `Prestamo`, o agregar 4 elementos a `persona.prestamosActivos` saltándose `R2`.
  - Devolver un `Insumo` directamente sin generar multa por retraso.

---

### 2. Violación de la Abstracción (`ABSTRACCION`)

**Qué deberíamos hacer en buena POO:** ocultar detalles de cálculo, almacenamiento y reglas detrás de abstracciones cohesivas y contratos claros (interfaces/clases con responsabilidades bien acotadas).

**Cómo lo violaremos en el POC:**
- **God Class `BibliotecaService`:** una única clase monolítica concentra:
  - Validación de reglas `R1–R6`.
  - Gestión de préstamos, devoluciones, multas, pagos de multas y aportes.
  - Cálculos de fecha límite, retrasos (días vs horas) y montos de multa.
  - Acceso directo a las listas/mapas internos del almacenamiento (`BibliotecaDataStore` expone campos públicos de instancia —`Map`, `List` y contadores `int`— directamente mutables sin interfaz de repositorio).
- **Strings mágicos y tipos primitivos por todas partes:** estados y tipos representados como `String` crudos (`"DISPONIBLE"`, `"PRESTADO"`, `"LIBRO"`, `"COMPUTADORA"`, `"ESTUDIANTE"`, `"INVESTIGADOR"`) repartidos por controladores, servicios y validaciones.
- **Fuga de representación interna:**
  - **Endpoints que devuelven directamente las entidades mutables:** `GET /api/sedes` (`List<Sede>`), `GET /api/personas` (`List<Persona>`), `GET /api/insumos` (`List<Insumo>`, exponiendo los campos irrelevantes en `null`), `GET /api/multas` (`List<Multa>`), `GET /api/operaciones` (`List<Operacion>`) y `POST /api/prestamos` (`ResponseEntity<Prestamo>`).
  - **Endpoints que usan DTO de respuesta:** `GET /api/prestamos` (`List<PrestamoResponse>`, DTO puro con el campo derivado `retrasado`), `POST /api/prestamos/devolucion` (`DevolucionResponse`), `POST /api/multas/{multaId}/pagar` (`PagarMultaResponse`) y `POST /api/aportes` (`ResponseEntity<AporteResponse>`) — estos tres últimos son `record` envoltorio que igualmente embeben entidades mutables (`Prestamo`, `Insumo`, `Multa`, `Operacion`). Adicionalmente, `POST /api/reset` devuelve `Map<String, String>`.

---

### 3. Violación de la Herencia (`HERENCIA`)

**Qué deberíamos hacer en buena POO:** modelar jerarquías coherentes donde cada subtipo tenga solo sus datos y comportamientos reales (o composición de roles/capacidades cuando un rol como `Bibliotecario` no comparte la semántica de prestatario).

**Cómo lo violaremos en el POC (dos caras complementarias):**
1. **Ausencia de herencia — Entidad Plana "Saco de Atributos" en `Insumo`:**
   - Una sola clase `Insumo` agrupa los datos propios de los 4 tipos:
     ```java
     public String codigo;
     public String titulo;
     public String sedeId;
     public String estado; // "DISPONIBLE" | "PRESTADO"
     public String tipo;   // "LIBRO" | "REVISTA" | "DVD" | "COMPUTADORA"
     // Datos propios mezclados (3 de 4 siempre quedan en null):
     public String autor;
     public String edicion;
     public Integer duracionMinutos;
     public String especificaciones;
     ```
   - Esto permite crear estados absurdos (un `LIBRO` con `especificaciones` y sin `autor`, o una `COMPUTADORA` con `edicion`) y obliga a validar manualmente qué campos no son `null` según `tipo`.
2. **Modelo plano forzado en `Persona` (sin separar el rol `Bibliotecario`):**
   - `Persona` contiene todos los atributos de prestatario (`prestamosActivos`, `sancionada`, `tipo`) y `BIBLIOTECARIO` se modela dentro de la misma clase plana mediante `tipo = "BIBLIOTECARIO"`, cargando `prestamosActivos` y `sancionada` que **nunca** debería tener, lo que obliga a chequeos explícitos como `if ("BIBLIOTECARIO".equals(persona.tipo))` en `registrarPrestamo` (`R5`) y `if (!"BIBLIOTECARIO".equals(bibliotecario.tipo))` en `obtenerBibliotecarioValido`.
   - Adicionalmente, `Operacion` replica el patrón de clase plana mezclando campos exclusivos de préstamo, devolución, multa y aporte en un solo objeto.

---

### 4. Violación del Polimorfismo (`POLIMORFISMO`)

**Qué deberíamos hacer en buena POO:** que cada subtipo de `Insumo` y `Persona` (o estrategia asociada) resuelva su propio plazo, tarifa, factor y permisos mediante despacho polimórfico sin preguntar por el tipo.

**Cómo lo violaremos en el POC:**
- **Explosión de `if / else if` y `switch` repetidos sobre `tipo`** dispersos en múltiples métodos de `BibliotecaService`:
  1. `calcularFechaLimite(Persona, Insumo, LocalDateTime)`:
     - `if/else` por `insumo.tipo` (`LIBRO` 14d, `REVISTA` 8d, `DVD` 4d, `COMPUTADORA` 2h).
     - `if/else` anidado para la excepción especial de `COMPUTADORA` + `INVESTIGADOR` (4h).
     - `if/else` por `persona.tipo` para el factor de plazo (`ESTUDIANTE` ×1, `PROFESOR` ×2, `INVESTIGADOR` ×2, `EXTERNO` ×0.5).
  2. `calcularUnidadesRetraso(Insumo, LocalDateTime, LocalDateTime)`:
     - `if ("COMPUTADORA".equals(insumo.tipo))` calcula horas con techo (`ceil`); en caso contrario calcula días con techo.
  3. `calcularMontoMulta(Persona, Insumo, long)`:
     - Nuevo `switch/if` por `insumo.tipo` para tarifa (`1000`, `500`, `2000`, `3000`).
     - Nuevo `switch/if` por `persona.tipo` para factor de multa (`1.0`, `0.5`, `1.0`, `2.0`).
  4. `registrarAporte(...)`:
     - `if/else` por `persona.tipo` para `R4` (solo `PROFESOR` o `INVESTIGADOR`).
     - `switch/if` por `insumo.tipo` para validar y copiar el campo propio (`autor`, `edicion`, `duracionMinutos`, `especificaciones`).
  5. `registrarPrestamo(...)`:
     - `if` explícito por `"BIBLIOTECARIO".equals(beneficiario.tipo)` (`R5`) y `"BIBLIOTECARIO".equals(registrador.tipo)`.

---

## Evidencia de Impacto en Mantenimiento (Checklist de Demostración)

Al finalizar el desarrollo, dejaremos evidencia medible respondiendo a dos escenarios de cambio reales:

1. **Escenario de mantenimiento M1 — Agregar un nuevo insumo (ej. `TABLET` o `AUDIOLIBRO`):**
   - Contar cuántos métodos, bloques `if/else` y campos `null` en `Insumo` hay que modificar.
   - Mostrar el riesgo de **olvido silencioso** (por ejemplo, actualizar el plazo base pero olvidar la tarifa o la validación de aporte, causando errores en producción o multas en `$0`).
2. **Escenario de mantenimiento M2 — Agregar un nuevo perfil de persona (ej. `EGRESADO`):**
   - Contar cuántos condicionales en `BibliotecaService` y validaciones dispersas hay que tocar (factor de plazo, factor de multa, permiso de aporte, permiso de préstamo, excepción de computadora).
3. **Escenario de mantenimiento M3 — Bug por mutación directa (falta de encapsulamiento):**
   - Demostrar con test automatizado cómo cualquier código que modifique atributos públicos rompe la coherencia entre `Insumo.estado`, `Prestamo.estado`, `Persona.prestamosActivos` y `Persona.sancionada`.
