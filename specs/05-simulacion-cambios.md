# 05. Simulación Reproducible de Cambios — Evidencia Real de M1 y M2

## Propósito

Este documento registra la medición real del costo de mantenimiento al introducir dos cambios de negocio sobre el backend actual **sin modificar el código de producción ni crear ramas/commits de git**:

- **M1 — Alta de un 5.º tipo de insumo (`AUDIOLIBRO`):** atributo propio `narrador`, plazo base de `7` días (medido en días, sin restricción de sede) y tarifa de multa de `$1.500` por día.
- **M2 — Alta de un 6.º perfil de persona (`EGRESADO`):** factor de plazo `0.75`, factor de multa `1.5` y permiso para realizar aportes (`R4`).

---

## Cómo reproducir la simulación

El script [simular-m1-m2.py](./simular-m1-m2.py) copia `apps/backend/src/main/java/com/sofka/bookstore` en un directorio temporal aislado (`tempfile.TemporaryDirectory`), aplica los cambios de M1, M2 y M1+M2 sobre esa copia, verifica que cada reemplazo coincida exactamente con el código real, calcula el diff y elimina la copia temporal al finalizar.

```bash
python3 specs/simular-m1-m2.py
```

> El código de producción en `apps/backend/src/main/java` permanece intacto tras la ejecución.

---

## Resultados Reales Medidos

### Punto de partida en `BibliotecaService.java`
Antes de aplicar cambios, la God Class `BibliotecaService.java` contiene:
- **24** referencias a `insumo.tipo` / `tipoNormalizado`.
- **17** referencias a `persona.tipo` / `aportante.tipo` / `bibliotecario.tipo`.

### Resumen cuantitativo por escenario

| Escenario | Archivos modificados en `src/main` | Líneas (`+` / `-`) en `src/main` | Bloques `if/else` modificados en `BibliotecaService` | Condicionales adicionales a auditar en `BibliotecaService` | Archivos de `src/test` rotos por cambio de firma |
|---|---:|---:|---:|---:|---:|
| **M1 (`AUDIOLIBRO`)** | **4** | `+34 / -11` | **3** | **3** | **2** |
| **M2 (`EGRESADO`)** | **3** *(1 mínimo solo en servicio)* | `+7 / -2` | **3** | **3** | **0** |
| **M1 + M2 combinados** | **5** | `+41 / -13` | **6** | **6** | **2** |

---

## Detalle de M1 — Alta de `AUDIOLIBRO`

### Archivos modificados en `src/main` (4 archivos, `+34 / -11` líneas)
1. `model/Insumo.java` (`+5 / -2`): agrega campo nullable `public String narrador;`, amplía el constructor y actualiza el comentario de tipos. Ahora **4 de 5** campos específicos quedan en `null` para cada instancia existente.
2. `dto/RegistrarAporteRequest.java` (`+2 / -1`): agrega el parámetro `String narrador` al `record`.
3. `repository/BibliotecaDataStore.java` (`+11 / -7`): obliga a editar las **7** llamadas semilla a `new Insumo(...)` añadiendo un `null` adicional (efecto dominó del constructor "Saco de Atributos") más el alta del audiolibro semilla `INS-AUD-1`.
4. `service/BibliotecaService.java` (`+16 / -1`): agrega variable `narrador`, actualiza la llamada `new Insumo(...)` en `registrarAporte` y modifica **3 bloques `if/else`**.

### Bloques `if/else` modificados en `BibliotecaService` (3 bloques obligatorios)
1. **`registrarAporte`**: nueva rama `else if ("AUDIOLIBRO".equals(tipoNormalizado))` para validar que `narrador` no esté vacío y asignarlo.
2. **`calcularFechaLimite`**: nueva rama `else if ("AUDIOLIBRO".equals(insumo.tipo))` con `plazoBaseDias = 7`.
3. **`calcularMontoMulta`**: nueva rama `else if ("AUDIOLIBRO".equals(insumo.tipo))` con `tarifaInsumo = 1500.0`.

### Condicionales adicionales que deben auditarse (3 puntos)
Aunque `AUDIOLIBRO` hereda el comportamiento por defecto (días y préstamo entre sedes), el desarrollador tiene que inspeccionar manualmente otros 3 sitios que consultan `insumo.tipo`:
- **`registrarPrestamo`**: `if ("COMPUTADORA".equals(insumo.tipo) && !persona.sedeId.equals(insumo.sedeId))`.
- **`calcularUnidadesRetraso`**: `if ("COMPUTADORA".equals(insumo.tipo))` (horas vs días).
- **`registrarDevolucion`**: `"COMPUTADORA".equals(insumo.tipo) ? "HORAS" : "DIAS"`.

> Si el nuevo tipo se prestara por horas o solo dentro de la sede (por ejemplo `TABLET`), habría que modificar los **6** condicionales en lugar de 3.

### Efecto dominó en constructores (medido con `grep`)
Cambiar la firma de `Insumo` y `RegistrarAporteRequest` impacta **15 invocaciones en total**:
- `new Insumo(...)`: **8** en `src/main` (7 en `BibliotecaDataStore` + 1 en `BibliotecaService.registrarAporte`) y **3** en `src/test` (`ViolacionesPooEvidenciaTest`).
- `new RegistrarAporteRequest(...)`: **4** en `src/test` (2 en `EscenariosNegocioTest` + 2 en `ViolacionesPooEvidenciaTest`), rompiendo la compilación de **2** archivos de pruebas.

---

## Detalle de M2 — Alta de `EGRESADO`

### Archivos modificados en `src/main` (3 archivos, `+7 / -2` líneas)
1. `service/BibliotecaService.java` (`+5 / -1`): modifica **3 bloques `if/else`**.
2. `model/Persona.java` (`+1 / -1`): actualiza la documentación de valores permitidos en el `String` mágico `tipo`.
3. `repository/BibliotecaDataStore.java` (`+1 / -0`): registra una persona semilla `PER-EGR-1` con tipo `"EGRESADO"`.

*(Nota: incluso omitiendo el comentario en `Persona` y la semilla en `BibliotecaDataStore`, el cambio mínimo sigue obligando a tocar **3 bloques `if/else` independientes** dentro de `BibliotecaService.java`.)*

### Bloques `if/else` modificados en `BibliotecaService` (3 bloques obligatorios)
1. **`registrarAporte`**: amplía el condicional de regla `R4` (`!"PROFESOR".equals(aportante.tipo) && !"INVESTIGADOR".equals(aportante.tipo) && !"EGRESADO".equals(aportante.tipo)`).
2. **`calcularFechaLimite`**: nueva rama `else if ("EGRESADO".equals(persona.tipo))` con `factorPlazo = 0.75`.
3. **`calcularMontoMulta`**: nueva rama `else if ("EGRESADO".equals(persona.tipo))` con `factorMulta = 1.5` — **punto crítico**, ya que antes del cambio el `else` por defecto cobraba silenciosamente con `factorMulta = 1.0` sin lanzar excepción.

### Condicionales adicionales que deben auditarse (3 puntos)
- **`registrarPrestamo`**: `if ("BIBLIOTECARIO".equals(persona.tipo))` (regla `R5`).
- **`calcularFechaLimite`**: `if ("INVESTIGADOR".equals(persona.tipo))` dentro de la excepción de `COMPUTADORA` (2h vs 4h).
- **`obtenerBibliotecarioValido`**: `if (!"BIBLIOTECARIO".equals(bibliotecario.tipo))`.

---

## Salida real de referencia (`python3 specs/simular-m1-m2.py`)

```text
=== SIMULACIÓN REPRODUCIBLE M1 (AUDIOLIBRO) Y M2 (EGRESADO) ===
Fuente analizada (intacta): apps/backend/src/main/java/com/sofka/bookstore
Referencias actuales en BibliotecaService.java: 24 sobre tipo de insumo, 17 sobre tipo de persona

--- M1_AUDIOLIBRO ---
Archivos modificados en src/main: 4 (+34 / -11 líneas)
  - dto/RegistrarAporteRequest.java (+2 / -1)
  - model/Insumo.java (+5 / -2)
  - repository/BibliotecaDataStore.java (+11 / -7)
  - service/BibliotecaService.java (+16 / -1)
Bloques if/else modificados en BibliotecaService: 3
  - BibliotecaService.registrarAporte: Nueva rama else if ("AUDIOLIBRO".equals(tipoNormalizado)) para validar/copiar narrador
  - BibliotecaService.calcularFechaLimite: Nueva rama else if ("AUDIOLIBRO".equals(insumo.tipo)) con plazoBaseDias = 7
  - BibliotecaService.calcularMontoMulta: Nueva rama else if ("AUDIOLIBRO".equals(insumo.tipo)) con tarifaInsumo = 1500.0

--- M2_EGRESADO ---
Archivos modificados en src/main: 3 (+7 / -2 líneas)
  - model/Persona.java (+1 / -1)
  - repository/BibliotecaDataStore.java (+1 / -0)
  - service/BibliotecaService.java (+5 / -1)
Bloques if/else modificados en BibliotecaService: 3
  - BibliotecaService.registrarAporte: Condicional de regla R4 ampliado con !"EGRESADO".equals(aportante.tipo)
  - BibliotecaService.calcularFechaLimite: Nueva rama else if ("EGRESADO".equals(persona.tipo)) con factorPlazo = 0.75
  - BibliotecaService.calcularMontoMulta: Nueva rama else if ("EGRESADO".equals(persona.tipo)) con factorMulta = 1.5 (antes caía en else 1.0)

--- M1_Y_M2_COMBINADO ---
Archivos modificados en src/main: 5 (+41 / -13 líneas)
  - dto/RegistrarAporteRequest.java (+2 / -1)
  - model/Insumo.java (+5 / -2)
  - model/Persona.java (+1 / -1)
  - repository/BibliotecaDataStore.java (+12 / -7)
  - service/BibliotecaService.java (+21 / -2)
Bloques if/else modificados en BibliotecaService: 6
  - BibliotecaService.registrarAporte: Nueva rama else if ("AUDIOLIBRO".equals(tipoNormalizado)) para validar/copiar narrador
  - BibliotecaService.calcularFechaLimite: Nueva rama else if ("AUDIOLIBRO".equals(insumo.tipo)) con plazoBaseDias = 7
  - BibliotecaService.calcularMontoMulta: Nueva rama else if ("AUDIOLIBRO".equals(insumo.tipo)) con tarifaInsumo = 1500.0
  - BibliotecaService.registrarAporte: Condicional de regla R4 ampliado con !"EGRESADO".equals(aportante.tipo)
  - BibliotecaService.calcularFechaLimite: Nueva rama else if ("EGRESADO".equals(persona.tipo)) con factorPlazo = 0.75
  - BibliotecaService.calcularMontoMulta: Nueva rama else if ("EGRESADO".equals(persona.tipo)) con factorMulta = 1.5 (antes caía en else 1.0)
```
