# 04. Evidencia de Impacto en Mantenimiento — Violando los Pilares de la POO

## Resumen Ejecutivo

El backend implementado cumple al 100 % las reglas de negocio (`R1–R6`), cálculos y los 13 escenarios (`E1–E13`) verificados por `EscenariosNegocioTest`. Sin embargo, al violar deliberadamente **Encapsulamiento, Abstracción, Herencia y Polimorfismo**, el sistema concentra **656 líneas en una sola clase monolítica (`BibliotecaService`)** y **25 marcadores explícitos de violación** (`// [VIOLACION-POO: ...]`) repartidos en **8 archivos Java** (verificados con `grep -rn "\[VIOLACION-POO" apps/backend/src/main/java/`) que hacen frágil cualquier cambio futuro.

---

## 1. Inventario de Violaciones en el Código Implementado

Desglose real de los **25 marcadores** `// [VIOLACION-POO: ...]`:
- **`ENCAPSULAMIENTO`:** 11 marcadores (`Sede`, `Persona`, `Insumo`, `Prestamo`, `Multa`, `Operacion`, `BibliotecaDataStore`, y 4 en `BibliotecaService`).
- **`ABSTRACCION`:** 2 marcadores (`BibliotecaDataStore`, `BibliotecaService` a nivel de clase).
- **`HERENCIA`:** 3 marcadores directos (`Insumo`, `Persona`, `Operacion`) + 1 marcador combinado (`POLIMORFISMO & HERENCIA` en `BibliotecaService.registrarAporte`).
- **`POLIMORFISMO`:** 8 marcadores directos (`BibliotecaService` a nivel de clase y 7 en métodos) + 1 marcador combinado (`POLIMORFISMO & HERENCIA` en `BibliotecaService.registrarAporte`).

| Pilar violado | Archivos y métodos afectados | Evidencia concreta en el código |
|---|---|---|
| **Encapsulamiento** | `Sede.java`, `Persona.java`, `Insumo.java`, `Prestamo.java`, `Multa.java`, `Operacion.java`, `BibliotecaDataStore.java`, `BibliotecaService.java` (`registrarPrestamo`, `registrarDevolucion` ×2, `pagarMulta`) | Todos los atributos de las entidades y los campos de instancia de `BibliotecaDataStore` (`store.insumos`, `store.prestamos`, `persona.prestamosActivos`, `persona.sancionada`, `insumo.estado`) son `public` mutables. No existe ningún método de dominio que proteja las transiciones de estado. |
| **Abstracción** | `BibliotecaService.java` (clase monolítica de 656 líneas), `BibliotecaDataStore.java` (clase de almacenamiento en memoria sin interfaz) | Una única God Class mezcla consultas, reglas `R1–R6`, cálculos de fechas/retrasos/multas, aportes, pagos y acceso directo a mapas/listas de instancia del almacenamiento sin interfaces ni contratos. |
| **Herencia** | `Insumo.java`, `Persona.java`, `Operacion.java`, `BibliotecaService.java` (`registrarAporte`) | `Insumo` usa el antipatrón "Saco de Atributos" (mezcla `autor`, `edicion`, `duracionMinutos` y `especificaciones`, dejando 3 de 4 en `null`). `Persona` obliga a que `BIBLIOTECARIO` cargue `sancionada` y `prestamosActivos` aunque nunca toma préstamos. `Operacion` mezcla en una clase plana 4 tipos de eventos distintos. |
| **Polimorfismo** | `BibliotecaService.java` (nivel de clase y métodos `registrarPrestamo` ×2, `registrarAporte` ×2, `calcularFechaLimite`, `calcularUnidadesRetraso`, `calcularMontoMulta`, `obtenerBibliotecarioValido`) | Múltiples bloques dispersos de `if / else if` sobre Strings mágicos (`"LIBRO"`, `"COMPUTADORA"`, `"PROFESOR"`, `"BIBLIOTECARIO"`) repiten las mismas ramificaciones por tipo en validaciones, plazos, retrasos, tarifas y aportes. |

---

## 2. Evidencia Automatizada (Pruebas que demuestran el riesgo)

Ejecutar `./mvnw test` en `apps/backend` corre **27 pruebas en 3 suites** que muestran la paradoja **"funciona hoy, falla al mantenerlo"**:

1. **`BookstoreBackendApplicationTests` (1 prueba — en verde):** verifica el arranque del contexto Spring Boot (`contextLoads`).
2. **`EscenariosNegocioTest` (15 pruebas — todas en verde):** demuestra que las reglas `R1–R6`, los escenarios `E1–E13`, la regla de sede de `COMPUTADORA` y el redondeo de fracción de retraso funcionan correctamente a través de los flujos normales.
3. **`ViolacionesPooEvidenciaTest` (11 pruebas — todas en verde demostrando corrupción real y costo de mantenimiento):**
   - `evidenciaViolacionEncapsulamiento_saltarseReglaR1`: cambia `persona.sancionada = false` directamente; el sistema otorga un préstamo a una persona con multas `PENDIENTE` rompiendo `R1`.
   - `evidenciaViolacionEncapsulamiento_doblePrestamo`: cambia `insumo.estado = "DISPONIBLE"` directamente; un mismo libro queda con **2 préstamos `ACTIVO` simultáneos** rompiendo `R6`.
   - `evidenciaViolacionEncapsulamiento_saltarseReglaR2CuatroPrestamos`: añade directamente 4 códigos a `persona.prestamosActivos`, excediendo el límite de 3 préstamos de `R2` sin que el sistema lo impida ni existan préstamos asociados.
   - `evidenciaViolacionEncapsulamiento_insumoPrestadoSinRegistroDePrestamo`: muta `insumo.estado = "PRESTADO"` sin crear ningún `Prestamo`; el insumo queda incoherente con `store.prestamos` y atrapado entre `R6` (no se puede prestar) y `R3` (no se puede devolver).
   - `evidenciaViolacionEncapsulamiento_devolucionManualSinMultaPorRetraso`: devuelve un insumo manualmente (`insumo.estado = "DISPONIBLE"` y remoción de `persona.prestamosActivos`) con 3 días de retraso real, comprobando que **no se genera multa ni sanción** y el `Prestamo` queda `ACTIVO`.
   - `evidenciaViolacionEncapsulamiento_desincronizacionCuatroEstadosM3`: reproduce el escenario `M3` mostrando cómo mutaciones parciales desincronizan simultáneamente `Insumo.estado` (`DISPONIBLE`), `Prestamo.estado` (`ACTIVO`), `Persona.prestamosActivos` (aún contiene el código) y `Persona.sancionada` (`false` pese a tener una multa `PENDIENTE`).
   - `evidenciaViolacionHerencia_insumoIncoherente`: crea un `LIBRO` sin `autor`, con `duracionMinutos = 120` y `especificaciones = "64GB RAM"` sin error de compilación.
   - `evidenciaViolacionHerencia_bibliotecarioConCupos`: asigna préstamos activos y sanción al `BIBLIOTECARIO`.
   - `evidenciaViolacionPolimorfismo_nuevoTipoNoSoportadoEnRuntime`: al introducir un tipo `"AUDIOLIBRO"`, el proyecto compila sin advertencias y explota en tiempo de ejecución tanto en `calcularFechaLimite` como en `calcularMontoMulta`.
   - `evidenciaViolacionPolimorfismo_egresadoCobraEnSilencioEnMultaM2`: crea una persona con tipo `"EGRESADO"` y verifica que `calcularMontoMulta` **no lanza excepción**, sino que cae silenciosamente en el `else` por defecto (`factorMulta = 1.0`), cobrando exactamente `$4.000` por 2 días de retraso en un DVD.
   - `evidenciaViolacionPolimorfismo_agregarTipoImpactaMultiplesSitios`: ejercita `"AUDIOLIBRO"` y `"EGRESADO"` contra los métodos de `BibliotecaService` y contabiliza **7 puntos afectados dispersos** (`registrarAporte[insumo]`, `calcularFechaLimite[insumo]`, `calcularMontoMulta[insumo]`, `registrarPrestamo[insumo]`, `registrarAporte[persona]`, `calcularFechaLimite[persona]` y `calcularMontoMulta[persona-else-silencioso]`).

---

## 3. Análisis de Impacto en Mantenimiento ("Pruebas de Dolor")

La simulación ejecutable y reproducible de `M1` y `M2` sobre una copia temporal del código (con conteo medido de archivos y bloques `if/else` modificados) está documentada en [05-simulacion-cambios.md](./05-simulacion-cambios.md).

### Escenario M1: El negocio pide agregar un 5.º tipo de insumo (`AUDIOLIBRO`)
Con **buena POO** (herencia + polimorfismo): se crea una nueva subclase `Audiolibro extends Insumo` (1 archivo nuevo); el compilador obliga a implementar su plazo base, unidad de tiempo, tarifa y dato propio sin tocar la lógica existente (**Principio Abierto/Cerrado**).

En **nuestro código actual**, agregar `AUDIOLIBRO` obliga a modificar **múltiples archivos y bloques condicionales dispersos**:
1. `Insumo.java`: agregar un nuevo campo nullable (ej. `public String narrador;`) y actualizar el constructor, dejando ahora 4 de 5 campos específicos en `null` en todos los demás insumos.
2. `RegistrarAporteRequest.java`: agregar el nuevo campo nullable al DTO de entrada.
3. `BibliotecaDataStore.java` (y constructores de `Insumo` en tests/semilla): actualizar cada invocación al constructor de `Insumo` por el nuevo parámetro.
4. `BibliotecaService.registrarAporte`: agregar rama `else if ("AUDIOLIBRO".equals(tipoNormalizado))` para validar y copiar el campo propio.
5. `BibliotecaService.calcularFechaLimite`: agregar rama `else if ("AUDIOLIBRO".equals(insumo.tipo))` con su plazo base.
6. `BibliotecaService.calcularMontoMulta`: agregar rama `else if ("AUDIOLIBRO".equals(insumo.tipo))` con su tarifa.
7. Puntos adicionales a revisar aunque no siempre requieran rama nueva si heredan el comportamiento por defecto: `BibliotecaService.calcularUnidadesRetraso`, `BibliotecaService.registrarDevolucion` (unidad de tiempo `"HORAS"` vs `"DIAS"`) y `BibliotecaService.registrarPrestamo` (restricción de sede).

**Riesgo real:** si un desarrollador olvida actualizar uno solo de esos bloques (por ejemplo `calcularMontoMulta`), el proyecto **compila sin errores** y el bug solo aparece en producción cuando alguien devuelve tarde un audiolibro.

### Escenario M2: El negocio pide agregar un 6.º perfil de persona (`EGRESADO`)
Con **buena POO**: se crea una nueva subclase/estrategia `Egresado` implementando sus factores de plazo, multa y permisos; el compilador garantiza la completitud.

En **nuestro código actual**, obliga a rastrear y editar múltiples bloques `if/else` independientes dentro de `BibliotecaService.java`:
1. `calcularFechaLimite`: agregar rama `else if ("EGRESADO".equals(persona.tipo))` para el factor de plazo (y revisar si tiene excepción especial en `COMPUTADORA`).
2. `calcularMontoMulta`: agregar rama `else if ("EGRESADO".equals(persona.tipo))` para el factor de multa — **ojo aquí:** como existe un `else { factorMulta = 1.0; }` por defecto, olvidar actualizar este método produce un **error silencioso de cobro** sin lanzar ninguna excepción (evidenciado en `evidenciaViolacionPolimorfismo_egresadoCobraEnSilencioEnMultaM2`).
3. `registrarAporte`: revisar/editar la validación de la regla `R4` (`!"PROFESOR".equals(aportante.tipo) && !"INVESTIGADOR".equals(aportante.tipo)`) para decidir si `EGRESADO` puede aportar material.
4. `registrarPrestamo`: revisar el `if` de permisos (`"BIBLIOTECARIO".equals(persona.tipo)`) y `BibliotecaDataStore.reset` si se agrega un usuario semilla del nuevo perfil.

### Escenario M3: Crecimiento del equipo y bugs por estado compartido
Como `BibliotecaDataStore` y todas las entidades exponen atributos `public` mutables, cualquier nuevo servicio, job nocturno o controlador que necesite operar sobre préstamos o multas puede modificar `insumo.estado`, `persona.sancionada` o `persona.prestamosActivos` olvidando actualizar las otras entidades relacionadas (evidenciado en `evidenciaViolacionEncapsulamiento_desincronizacionCuatroEstadosM3`). La coherencia del sistema depende únicamente de la memoria y disciplina del desarrollador, no del diseño de objetos.

---

## Conclusión para el Contraste

Violar los pilares de la POO **no impide que una primera versión pase los casos de uso (`E1–E13`)**. El costo real aparece en la **etapa de mantenimiento**:
- **Sin Encapsulamiento:** las reglas de negocio se pueden evadir desde cualquier punto y el estado se desincroniza.
- **Sin Abstracción:** `BibliotecaService` crece sin límite y acopla toda la aplicación a detalles internos de almacenamiento.
- **Sin Herencia adecuada:** los modelos acumulan campos `null` y atributos sin sentido (`Bibliotecario` con `sancionada`).
- **Sin Polimorfismo:** cada cambio de catálogo o perfil dispara modificaciones en cadena sobre múltiples `if/else`, multiplicando el riesgo de regresiones y errores silenciosos.
