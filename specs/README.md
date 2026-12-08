# Especificaciones del Proyecto — POC Biblioteca

Este directorio contiene el contexto técnico y funcional para desarrollar el proyecto definido en [README.md](../README.md).

## Índice

1. [01-architecture-and-stack.md](./01-architecture-and-stack.md) — Stack LTS, estructura de carpetas (`apps/backend` y `apps/frontend`) y convenciones de desarrollo.
2. [02-oop-violations-catalog.md](./02-oop-violations-catalog.md) — Catálogo explícito de las violaciones a los 4 pilares de la POO que se implementarán en el backend y cómo se evidenciará su impacto en el mantenimiento.
3. [03-api-contract-and-scenarios.md](./03-api-contract-and-scenarios.md) — Contrato REST API, datos semilla, mapeo de reglas (`R1–R6`), cálculos y escenarios verificables (`E1–E13`).
4. [04-evidencia-mantenimiento-poo.md](./04-evidencia-mantenimiento-poo.md) — Reporte de evidencia real por clase y método, pruebas de corrupción de estado y análisis de impacto en mantenimiento (`M1–M3`).
5. [05-simulacion-cambios.md](./05-simulacion-cambios.md) y [simular-m1-m2.py](./simular-m1-m2.py) — Simulación reproducible en copia temporal del alta de `AUDIOLIBRO` (`M1`) y `EGRESADO` (`M2`) con conteo medido de archivos y bloques `if/else` afectados.
6. [../docs/guia-violaciones-poo.html](../docs/guia-violaciones-poo.html) — Guía visual interactiva (HTML autónomo, abrir directo en el navegador) que contrasta los 4 pilares, simula cambios de escalabilidad (`AUDIOLIBRO`, `EGRESADO`) y explica qué replicar en la interfaz y en los tests.

## Orden sugerido de desarrollo

1. **Backend (dominio deliberadamente acoplado + API REST):** implementar modelos anémicos/planos, repositorio en memoria con datos semilla, `BibliotecaService` (God Class con violaciones documentadas) y controladores REST.
2. **Pruebas automatizadas (JUnit 5):** cubrir `E1–E13` + pruebas de evidencia que demuestren corrupción de estado por falta de encapsulamiento.
3. **Frontend (interfaz sencilla y limpia):** construir las pantallas por feature (`sedes`, `personas`, `insumos`, `prestamos`, `multas`, `aportes`) consumiendo la API vía el cliente centralizado de Axios, formularios con React Hook Form + Zod y estilos con Tailwind CSS v4.
4. **Evidencia de mantenimiento:** documentar el análisis de impacto (archivos y bloques `if/else` afectados) al simular cambios de negocio (nuevo tipo de insumo y nuevo perfil de persona).
