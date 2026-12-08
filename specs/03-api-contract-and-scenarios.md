# 03. Contrato API REST, Datos Semilla y Escenarios (`E1–E13`)

## Convenciones Generales de la API

- **Base URL:** `http://localhost:8080/api`
- **Formato:** JSON (`application/json`)
- **Fechas:** ISO-8601 (`YYYY-MM-DDTHH:mm:ss`, `LocalDateTime` en Java).
- **Formato estándar de error:**
  ```json
  {
    "message": "La persona está sancionada y no puede tomar préstamos.",
    "rule": "R1"
  }
  ```
  - `400 Bad Request`: datos faltantes o inválidos en la petición.
  - `404 Not Found`: entidad (`sede`, `persona`, `insumo`, `prestamo`, `multa`) no encontrada.
  - `409 Conflict`: violación de regla de negocio (`R1`–`R6`) o transición de estado inválida.

---

## Catálogo de Endpoints

### 1. Salud y Consultas Base
| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/health` | Estado del backend (`status`, `service`, `timestamp`). |
| `GET` | `/api/sedes` | Lista todas las sedes registradas. |
| `GET` | `/api/personas` | Lista personas (con filtro opcional `?sedeId=...&tipo=...`). Incluye `sancionada` y `prestamosActivos`. |
| `GET` | `/api/insumos` | Lista insumos (con filtro opcional `?sedeId=...&tipo=...&estado=...`). |
| `GET` | `/api/prestamos` | Lista préstamos (con filtro opcional `?estado=ACTIVO\|DEVUELTO&personaId=...`). Incluye bandera calculada `retrasado`. |
| `GET` | `/api/multas` | Lista multas (con filtro opcional `?estado=PENDIENTE\|PAGADA&personaId=...`). |
| `GET` | `/api/operaciones` | Historial cronológico de operaciones registradas por bibliotecarios. |

### 2. Operaciones de Negocio

#### Registrar Préstamo (`POST /api/prestamos`)
Protege: `R1`, `R2`, `R5`, `R6` (además exige que `bibliotecarioId` sea de tipo `BIBLIOTECARIO`).
```json
{
  "bibliotecarioId": "PER-BIB-1",
  "personaId": "PER-EST-1",
  "insumoCodigo": "INS-LIB-1",
  "fechaPrestamo": "2026-12-08T09:00:00"
}
```
> `fechaPrestamo` es opcional; si se omite, se usa `LocalDateTime.now()`. Se permite enviarla para facilitar pruebas y demos de fechas límite y retrasos.

**Respuesta (`201 Created`):** objeto `Prestamo` con `id`, `personaId`, `insumoCodigo`, `bibliotecarioId`, `fechaPrestamo`, `fechaLimite`, `fechaDevolucion: null`, `estado: "ACTIVO"`.

---

#### Registrar Devolución (`POST /api/prestamos/devolucion`)
Protege: `R3` (no se puede devolver un insumo que no tiene un préstamo activo).
```json
{
  "bibliotecarioId": "PER-BIB-1",
  "insumoCodigo": "INS-DVD-1",
  "fechaDevolucion": "2026-12-12T10:00:00"
}
```
> `fechaDevolucion` es opcional; si se omite, se usa `LocalDateTime.now()`.

**Respuesta (`200 OK`):**
```json
{
  "prestamo": { "...": "estado DEVUELTO, fechaDevolucion diligenciada" },
  "insumo": { "...": "estado DISPONIBLE" },
  "multaGenerada": {
    "id": "MUL-1",
    "personaId": "PER-EXT-1",
    "prestamoId": "PRE-1",
    "unidadesRetraso": 2,
    "monto": 8000,
    "estado": "PENDIENTE"
  }
}
```
> Si se devuelve a tiempo (`fechaDevolucion <= fechaLimite`), `multaGenerada` es `null`.

---

#### Pagar Multa (`POST /api/multas/{multaId}/pagar`)
Cambia el estado de la multa de `PENDIENTE` a `PAGADA`. Si la persona ya no tiene ninguna otra multa en estado `PENDIENTE`, su estado pasa de `sancionada = true` a `sancionada = false` (`Habilitada`).
```json
{
  "bibliotecarioId": "PER-BIB-1"
}
```
**Respuesta (`200 OK`):** devuelve la `multa` actualizada y el estado actual `personaSancionada` (`true`/`false`).

---

#### Registrar Aporte (`POST /api/aportes`)
Protege: `R4` (solo `PROFESOR` e `INVESTIGADOR` pueden aportar; siempre registrado por un `BIBLIOTECARIO`).
```json
{
  "bibliotecarioId": "PER-BIB-1",
  "personaId": "PER-PRO-1",
  "sedeId": "SEDE-CENTRAL",
  "codigo": "INS-DVD-99",
  "titulo": "Clean Architecture Documentary",
  "tipo": "DVD",
  "autor": null,
  "edicion": null,
  "duracionMinutos": 95,
  "especificaciones": null
}
```
**Respuesta (`201 Created`):** devuelve el `insumo` nuevo creado en estado `DISPONIBLE` y el registro de `operacion`.

---

## Matriz de Reglas, Cálculos y Escenarios

### Reglas de Negocio
| Código | Regla | HTTP |
|---|---|---|
| `R1` | Una persona sancionada no puede tomar préstamos | `409` |
| `R2` | Una persona no puede tener más de 3 insumos prestados al mismo tiempo | `409` |
| `R3` | No se puede devolver un insumo que no tiene un préstamo activo | `409` |
| `R4` | Solo `PROFESOR` e `INVESTIGADOR` pueden hacer aportes | `409` |
| `R5` | El `BIBLIOTECARIO` no puede tomar insumos prestados | `409` |
| `R6` | Solo se puede prestar un insumo que esté `DISPONIBLE` | `409` |

### Resumen de Cálculos
- **Plazo base:** `LIBRO` = 14 días, `REVISTA` = 8 días, `DVD` = 4 días, `COMPUTADORA` = 2 horas.
- **Factores por persona:**
  - `ESTUDIANTE`: plazo ×1, multa ×1
  - `PROFESOR`: plazo ×2, multa ×0.5
  - `INVESTIGADOR`: plazo ×2, multa ×1
  - `EXTERNO`: plazo ×0.5, multa ×2
- **Excepción `COMPUTADORA`:** no aplica factor de plazo; todos tienen **2 horas**, salvo `INVESTIGADOR` que tiene **4 horas**.
- **Retraso:** diferencia positiva entre `fechaLimite` y `fechaDevolucion`, redondeada hacia arriba (`ceil`) a días completos (u horas completas para `COMPUTADORA`). Cualquier fracción iniciada cuenta como 1 unidad.
- **Tarifa de multa:** `LIBRO` = `$1.000`/día, `REVISTA` = `$500`/día, `DVD` = `$2.000`/día, `COMPUTADORA` = `$3.000`/hora.
- **Monto de multa:** `unidadesRetraso * tarifaInsumo * factorMultaPersona`.

### Escenarios de Verificación (`E1–E13`)
Todos deben estar cubiertos por tests JUnit 5 y ejecutables desde la interfaz React:
- `E1`: Estudiante pide libro disponible → préstamo activo, libro prestado, fecha límite +14 días.
- `E2`: Profesor devuelve revista a tiempo → devolución sin multa, revista disponible.
- `E3`: Investigador toma computadora → fecha límite +4 horas.
- `E4`: Profesor aporta DVD nuevo → se crea DVD disponible en la sede.
- `E5`: Persona sancionada pide libro → rechazado (`R1`).
- `E6`: Persona con 3 préstamos activos pide un 4.º insumo → rechazado (`R2`).
- `E7`: Devolver DVD que nadie tiene prestado → rechazado (`R3`).
- `E8`: Estudiante intenta hacer un aporte → rechazado (`R4`).
- `E9`: Bibliotecario intenta tomar libro prestado → rechazado (`R5`).
- `E10`: Prestar libro que ya está prestado → rechazado (`R6`).
- `E11`: Externo devuelve DVD con 2 días de retraso → multa `$8.000` pendiente, persona sancionada.
- `E12`: Persona paga su única multa → multa pagada, persona habilitada.
- `E13`: Persona con 2 multas paga solo una → multa pagada, persona sigue sancionada.

---

## Datos Semilla Iniciales (Al arrancar el Backend)

Para poder probar inmediatamente todos los escenarios desde la UI:
- **Sedes (2):** `SEDE-CENTRAL` (Sede Central), `SEDE-NORTE` (Sede Norte).
- **Personas (6):**
  - `PER-BIB-1`: Laura Gómez (`BIBLIOTECARIO`, `SEDE-CENTRAL`)
  - `PER-EST-1`: Carlos Ruiz (`ESTUDIANTE`, `SEDE-CENTRAL`)
  - `PER-PRO-1`: Ana Martínez (`PROFESOR`, `SEDE-CENTRAL`)
  - `PER-INV-1`: Dr. Mateo Silva (`INVESTIGADOR`, `SEDE-NORTE`)
  - `PER-EXT-1`: Jorge Pérez (`EXTERNO`, `SEDE-CENTRAL`)
  - `PER-EST-2`: Sofía Castro (`ESTUDIANTE`, `SEDE-NORTE`)
- **Insumos (6):**
  - `INS-LIB-1`: *Design Patterns* (`LIBRO`, autor: Gang of Four, `SEDE-CENTRAL`, `DISPONIBLE`)
  - `INS-LIB-2`: *Refactoring* (`LIBRO`, autor: Martin Fowler, `SEDE-CENTRAL`, `DISPONIBLE`)
  - `INS-LIB-3`: *Effective Java* (`LIBRO`, autor: Joshua Bloch, `SEDE-NORTE`, `DISPONIBLE`)
  - `INS-REV-1`: *IEEE Software* (`REVISTA`, edición: Vol. 43 No. 2, `SEDE-CENTRAL`, `DISPONIBLE`)
  - `INS-DVD-1`: *OOP Antipatterns Talk* (`DVD`, duración: 90 min, `SEDE-CENTRAL`, `DISPONIBLE`)
  - `INS-COM-1`: *Workstation Lab 01* (`COMPUTADORA`, especificaciones: 32GB RAM / 1TB SSD, `SEDE-NORTE`, `DISPONIBLE`)
