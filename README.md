# POC Biblioteca: violando los pilares de la POO

## Integrantes

- Kevin Herrera
- Kevin Tapia
- Jose David Herrera

## 1. Visión y alcance

Sistema mínimo de gestión de una biblioteca. Permite que personas con distintos perfiles tomen prestados y devuelvan insumos (libros, revistas, DVD, computadoras), y que ciertos perfiles aporten nuevo material. El sistema sanciona con multas los retrasos.

**Incluye:** una interfaz gráfica sencilla para ejecutar las operaciones del negocio.

**Fuera de alcance:** pagos reales, inventario detallado y autenticación.

## 2. Sede

Lugar físico de la biblioteca. Cada **insumo** pertenece a una sede y cada **persona** se registra en una sede. Una biblioteca puede tener varias sedes.

## 3. Personas

Toda persona tiene: identificación, nombre, sede, estado de sanción (activa o no) y los insumos que tiene prestados.

| Tipo | Quién es | Plazo de préstamo | Puede aportar | Particularidad |
|---|---|---|---|---|
| **Estudiante** | Alumno | Corto | No | Perfil base |
| **Profesor** | Docente | Largo | Sí | Multas reducidas |
| **Investigador** | Académico externo | Largo | Sí | Puede tomar computadoras por más tiempo |
| **Externo** | Público general | Muy corto | No | Multa más alta |
| **Bibliotecario** | Personal de la biblioteca | N/A | No | Solo gestiona (registra préstamos y devoluciones); no toma insumos prestados para sí |

## 4. Insumos

Todo insumo tiene: código, título, sede y estado (disponible o prestado).

| Tipo | Dato propio | Plazo de préstamo | Multa por retraso |
|---|---|---|---|
| **Libro** | Autor | Largo | Por día |
| **Revista** | Edición | Corto | Por día |
| **DVD** | Duración | Muy corto | Por día, más alta |
| **Computadora** | Especificaciones | Por horas, solo dentro de la sede | Por hora |

> Los plazos y montos exactos se fijan en la ronda de reglas y cálculos. Lo importante aquí es que **difieren por tipo**.

## 5. Operaciones

Una operación es un hecho entre una persona y un insumo que deja registro. Todas las operaciones las **registra un bibliotecario**, quien nunca es el beneficiario. Toda operación tiene fecha y la persona involucrada.

| Operación | Qué representa | Quién es el beneficiario | Efecto en el insumo | Efecto en la persona |
|---|---|---|---|---|
| **Préstamo** | Entrega de un insumo disponible por un plazo | Estudiante, Profesor, Investigador, Externo | Pasa a *prestado* | Ocupa un cupo (máximo 3) |
| **Devolución** | Regreso de un insumo prestado | Quien lo tiene prestado | Pasa a *disponible* | Libera un cupo; si hubo retraso, se genera una multa |
| **Multa** | Cobro por devolver tarde | Se genera automáticamente | Ninguno | Queda *sancionada* mientras tenga multas pendientes |
| **Aporte** | Incorporación de un insumo nuevo a una sede | Solo Profesor e Investigador | Se crea un insumo nuevo, *disponible* | Ninguno |

**Datos del préstamo:** persona, insumo, fecha de préstamo, fecha límite (según el tipo de persona y de insumo) y fecha de devolución (vacía hasta que se devuelve). Un préstamo con la fecha límite superada y sin devolución se considera *retrasado*.

**Datos de la multa:** persona, préstamo que la originó y monto (según el tipo de persona y de insumo).

**Datos del aporte:** persona que aporta, insumo nuevo creado (de cualquier tipo, con sus datos propios) y sede donde queda.

## 6. Estados

| Entidad | Estados y transiciones |
|---|---|
| **Insumo** | `Disponible → Prestado → Disponible` |
| **Préstamo** | `Activo → Devuelto` (si se supera la fecha límite estando activo, está retrasado) |
| **Persona** | `Habilitada ⇄ Sancionada`. Se sanciona al generarse una multa y se habilita cuando **todas** sus multas están pagadas |
| **Multa** | `Pendiente → Pagada` (el pago solo cambia el estado, sin dinero real) |

## 7. Reglas de negocio

**Reglas principales (el sistema siempre debe protegerlas):**

| # | Regla |
|---|---|
| R1 | Una persona sancionada no puede tomar préstamos |
| R2 | Una persona no puede tener más de 3 insumos prestados al mismo tiempo |
| R3 | No se puede devolver un insumo que no tiene un préstamo activo |
| R4 | Solo Profesor e Investigador pueden hacer aportes |

**Reglas complementarias:**

| # | Regla |
|---|---|
| R5 | El bibliotecario no puede tomar insumos prestados |
| R6 | Solo se puede prestar un insumo que esté disponible |

## 8. Cálculos

**Fecha límite** = fecha del préstamo + plazo base del insumo × factor de plazo de la persona.

| Insumo | Plazo base |
|---|---|
| Libro | 14 días |
| Revista | 8 días |
| DVD | 4 días |
| Computadora | 2 horas |

| Persona | Factor de plazo | Factor de multa |
|---|---|---|
| Estudiante | ×1 | ×1 |
| Profesor | ×2 | ×0.5 |
| Investigador | ×2 | ×1 |
| Externo | ×0.5 | ×2 |

**Excepción en la computadora:** el factor de plazo no aplica. Todos tienen 2 horas, salvo el Investigador, que tiene 4.

**Retraso** = tiempo entre la fecha límite y la fecha de devolución, en días completos (horas completas en la computadora). Cada fracción iniciada cuenta como una unidad.

**Monto de la multa** = unidades de retraso × tarifa del insumo × factor de multa de la persona.

| Insumo | Tarifa |
|---|---|
| Libro | $1.000 por día |
| Revista | $500 por día |
| DVD | $2.000 por día |
| Computadora | $3.000 por hora |

**Ejemplo:** un Externo devuelve un DVD con 2 días de retraso. Multa = 2 × $2.000 × 2 = $8.000.

## 9. Escenarios de uso

**Flujos normales**

| # | Escenario | Resultado esperado |
|---|---|---|
| E1 | Un Estudiante pide un libro disponible | Préstamo activo, libro *prestado*, fecha límite a 14 días |
| E2 | Un Profesor devuelve una revista a tiempo | Devolución sin multa, revista *disponible* |
| E3 | Un Investigador toma una computadora | Fecha límite a 4 horas |
| E4 | Un Profesor aporta un DVD nuevo | Se crea un DVD *disponible* en la sede |

**Flujos que el sistema debe rechazar (uno por regla)**

| # | Escenario | Regla protegida |
|---|---|---|
| E5 | Una persona sancionada pide un libro | R1 |
| E6 | Una persona con 3 préstamos activos pide un cuarto insumo | R2 |
| E7 | Se intenta devolver un DVD que nadie tiene prestado | R3 |
| E8 | Un Estudiante intenta hacer un aporte | R4 |
| E9 | Un Bibliotecario intenta tomar un libro prestado | R5 |
| E10 | Se intenta prestar un libro que ya está prestado | R6 |

**Flujo con multa y sanción**

| # | Escenario | Resultado esperado |
|---|---|---|
| E11 | Un Externo devuelve un DVD con 2 días de retraso | Multa de $8.000 *pendiente*; persona *sancionada* |
| E12 | Esa persona paga su única multa | Multa *pagada*; persona *habilitada* |
| E13 | Una persona con 2 multas paga solo una | Sigue *sancionada* |
