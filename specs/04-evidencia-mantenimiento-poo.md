# 04. Evidencia de Impacto en Mantenimiento — Violando los Pilares de la POO

## Resumen Ejecutivo

El backend implementado cumple al 100 % las reglas de negocio (`R1–R6`), cálculos y los 13 escenarios (`E1–E13`) verificados por `EscenariosNegocioTest`. Sin embargo, al violar deliberadamente **Encapsulamiento, Abstracción, Herencia y Polimorfismo**, el sistema concentra **656 líneas en una sola clase monolítica (`BibliotecaService`)** y **25 puntos explícitos de violación** (`// [VIOLACION-POO: ...]`) que hacen frágil cualquier cambio futuro.

---

## 1. Inventario de Violaciones en el Código Implementado

| Pilar violado | Archivos afectados | Evidencia concreta en el código |
|---|---|---|
| **Encapsulamiento** | `Sede.java`, `Persona.java`, `Insumo.java`, `Prestamo.java`, `Multa.java`, `Operacion.java`, `BibliotecaDataStore.java`, `BibliotecaService.java` (líneas 199, 259, 297, 350) | Todos los atributos y colecciones internas (`store.insumos`, `persona.prestamosActivos`, `persona.sancionada`, `insumo.estado`) son `public` mutables. No existe ningún método de dominio que proteja las transiciones de estado. |
| **Abstracción** | `BibliotecaService.java` (línea 26, 656 líneas), `BibliotecaDataStore.java` (línea 16) | Una única God Class mezcla consultas, reglas `R1–R6`, cálculos de fechas/retrasos/multas, aportes, pagos y acceso directo a mapas/listas del almacenamiento sin interfaces ni contratos. |
| **Herencia** | `Insumo.java` (línea 5), `Persona.java` (línea 8), `Operacion.java` (línea 6) | `Insumo` usa el antipatrón "Saco de Atributos" (mezcla `autor`, `edicion`, `duracionMinutos` y `especificaciones`, dejando 3 de 4 en `null`). `Persona` obliga a que `BIBLIOTECARIO` cargue `sancionada` y `prestamosActivos` aunque nunca toma préstamos. |
| **Polimorfismo** | `BibliotecaService.java` (líneas 136, 173, 400, 424, 491, 538, 550, 594) | 8 bloques dispersos de `if / else if` sobre Strings mágicos (`"LIBRO"`, `"COMPUTADORA"`, `"PROFESOR"`, `"BIBLIOTECARIO"`) repiten las mismas ramificaciones por tipo en validaciones, plazos, retrasos, tarifas y aportes. |

---

## 2. Evidencia Automatizada (Pruebas que demuestran el riesgo)

Ejecutar `./mvnw test` en `apps/backend` corre dos suites que muestran la paradoja **"funciona hoy, falla al mantenerlo"**:

1. **`EscenariosNegocioTest` (15 pruebas — todas en verde):** demuestra que las reglas `R1–R6` y los escenarios `E1–E13` funcionan correctamente a través de los flujos normales.
2. **`ViolacionesPooEvidenciaTest` (5 pruebas — todas en verde demostrando corrupción real):**
   - `evidenciaViolacionEncapsulamiento_saltarseReglaR1`: cambia `persona.sancionada = false` directamente; el sistema otorga un préstamo a una persona con multas `PENDIENTE` rompiendo `R1`.
   - `evidenciaViolacionEncapsulamiento_doblePrestamo`: cambia `insumo.estado = "DISPONIBLE"` directamente; un mismo libro queda con **2 préstamos `ACTIVO` simultáneos** rompiendo `R6`.
   - `evidenciaViolacionHerencia_insumoIncoherente`: crea un `LIBRO` sin `autor`, con `duracionMinutos = 120` y `especificaciones = "64GB RAM"` sin error de compilación.
   - `evidenciaViolacionHerencia_bibliotecarioConCupos`: asigna préstamos activos y sanción al `BIBLIOTECARIO`.
   - `evidenciaViolacionPolimorfismo_nuevoTipoNoSoportadoEnRuntime`: al introducir un tipo `"AUDIOLIBRO"`, el proyecto compila sin advertencias y explota en tiempo de ejecución tanto en `calcularFechaLimite` como en `calcularMontoMulta`.

---

## 3. Análisis de Impacto en Mantenimiento ("Pruebas de Dolor")

### Escenario M1: El negocio pide agregar un 5.º tipo de insumo (`AUDIOLIBRO`)
Con **buena POO** (herencia + polimorfismo): se crea una nueva subclase `Audiolibro extends Insumo` (1 archivo nuevo); el compilador obliga a implementar su plazo base, unidad de tiempo, tarifa y dato propio sin tocar la lógica existente (**Principio Abierto/Cerrado**).

En **nuestro código actual**, agregar `AUDIOLIBRO` obliga a modificar **múltiples clases y 5 puntos dispersos**:
1. `Insumo.java`: agregar un nuevo campo nullable (ej. `public String narrador;`), ahora dejando 4 de 5 campos en `null` en todos los demás insumos.
2. `RegistrarAporteRequest.java`: agregar el nuevo campo nullable al DTO.
3. `BibliotecaService.registrarAporte` (línea 424): agregar rama `else if ("AUDIOLIBRO".equals(tipoNormalizado))` para validar y copiar el campo.
4. `BibliotecaService.calcularFechaLimite` (línea 491): agregar rama `else if ("AUDIOLIBRO".equals(insumo.tipo))`.
5. `BibliotecaService.calcularUnidadesRetraso` (línea 538): revisar si cobra por horas o días.
6. `BibliotecaService.calcularMontoMulta` (línea 550): agregar rama `else if ("AUDIOLIBRO".equals(insumo.tipo))`.
7. `BibliotecaService.registrarPrestamo` (línea 173): revisar si aplica restricción de sede.

**Riesgo real:** si un desarrollador olvida actualizar uno solo de esos bloques (por ejemplo `calcularMontoMulta`), el proyecto **compila sin errores** y el bug solo aparece en producción cuando alguien devuelve tarde un audiolibro.

### Escenario M2: El negocio pide agregar un 6.º perfil de persona (`EGRESADO`)
Con **buena POO**: se crea una nueva subclase/estrategia `Egresado` implementando sus factores de plazo, multa y permisos; el compilador garantiza la completitud.

En **nuestro código actual**, obliga a rastrear y editar al menos **4 bloques `if/else` independientes** dentro de `BibliotecaService.java`:
1. `registrarPrestamo` (línea 136): permisos de préstamo.
2. `registrarAporte` (línea 400): regla `R4` (decidir si puede aportar).
3. `calcularFechaLimite` (líneas 491–534): factor de plazo y excepción de `COMPUTADORA`.
4. `calcularMontoMulta` (líneas 576–586): factor de multa — **ojo aquí:** como existe un `else { factorMulta = 1.0; }` por defecto en la línea 584, olvidar actualizar este método produce un **error silencioso de cobro** sin lanzar ninguna excepción.

### Escenario M3: Crecimiento del equipo y bugs por estado compartido
Como `BibliotecaDataStore` y todas las entidades exponen atributos `public` mutables, cualquier nuevo servicio, job nocturno o controlador que necesite operar sobre préstamos o multas puede modificar `insumo.estado`, `persona.sancionada` o `persona.prestamosActivos` olvidando actualizar las otras 2 entidades relacionadas. La coherencia del sistema depende únicamente de la memoria y disciplina del desarrollador, no del diseño de objetos.

---

## Conclusión para el Contraste

Violar los pilares de la POO **no impide que una primera versión pase los casos de uso (`E1–E13`)**. El costo real aparece en la **etapa de mantenimiento**:
- **Sin Encapsulamiento:** las reglas de negocio se pueden evadir desde cualquier punto y el estado se desincroniza.
- **Sin Abstracción:** `BibliotecaService` crece sin límite y acopla toda la aplicación a detalles internos de almacenamiento.
- **Sin Herencia adecuada:** los modelos acumulan campos `null` y atributos sin sentido (`Bibliotecario` con `sancionada`).
- **Sin Polimorfismo:** cada cambio de catálogo o perfil dispara modificaciones en cadena sobre múltiples `if/else`, multiplicando el riesgo de regresiones y errores silenciosos.
