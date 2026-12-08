# 01. Arquitectura y Stack Tecnológico (LTS)

## Propósito y Contraste de Diseño

El proyecto separa intencionalmente la calidad estructural de sus dos capas para que el análisis pedagógico sea inequívoco:

- **Backend (`apps/backend` — Spring Boot / Java):** aloja toda la lógica de dominio y **viola deliberadamente los 4 pilares de la POO** (Encapsulamiento, Abstracción, Herencia y Polimorfismo), documentando cada violación y su impacto en mantenibilidad.
- **Frontend (`apps/frontend` — React + Vite):** actúa exclusivamente como una **interfaz gráfica sencilla y desacoplada** para ejecutar las operaciones de negocio y visualizar estados. Mantiene una arquitectura limpia basada en Feature-Sliced Design (FSD) para no mezclar ruido de UI con las fallas de POO del dominio.

---

## Versiones Base (LTS y Estables)

### Backend (`apps/backend`)
- **Java:** 25 LTS (`temurin-25`, definido en `.mise.toml` y `pom.xml`)
- **Framework:** Spring Boot `4.2.0` (`spring-boot-starter-webmvc`)
- **Build tool:** Maven Wrapper (`./mvnw`)
- **Testing:** `spring-boot-starter-webmvc-test` (JUnit 5 + MockMvc)
- **Persistencia:** En memoria (`ConcurrentHashMap` / `ArrayList` con datos semilla al iniciar). No se usa base de datos externa para mantener el foco en los objetos, el estado mutable compartido y las reglas de negocio.

### Frontend (`apps/frontend`)
- **Runtime:** Node.js 24 LTS + `pnpm` 12
- **Librería UI:** React 19 + TypeScript estricto
- **Bundler:** Vite 8 (`@vitejs/plugin-react`)
- **Estilos:** Tailwind CSS v4 (`@tailwindcss/vite`, sintaxis `@import "tailwindcss";`)
- **Linter y Formateador:** Biome 2.6 (`@biomejs/biome`, sin ESLint ni Prettier)
- **HTTP Centralizado:** Axios (`src/shared/http/apiClient.ts`)
- **Formularios y Validación:** React Hook Form + Zod v4 + `@hookform/resolvers`

---

## Estructura de Carpetas

```text
poc-bookstore-domain/
├── README.md                              # Definición oficial del dominio (R1–R6, cálculos, E1–E13)
├── .mise.toml                             # Versiones LTS fijadas (Java 25, Node 24, pnpm 12)
├── specs/                                 # Contexto y especificaciones de desarrollo
├── apps/
│   ├── backend/                           # Spring Boot 4.2 + Java 25 LTS
│   │   ├── pom.xml
│   │   ├── mvnw
│   │   └── src/
│   │       ├── main/java/com/sofka/bookstore/
│   │       │   ├── config/                # CORS y configuración mínima
│   │       │   ├── controller/            # Controladores REST (/api/**)
│   │       │   ├── dto/                   # Requests/Responses JSON
│   │       │   ├── model/                 # Entidades con violaciones de POO (campos públicos, tipos por String)
│   │       │   ├── repository/            # Almacenamiento en memoria y datos semilla
│   │       │   └── service/               # BibliotecaService (God Class con if/else masivos)
│   │       └── test/java/com/sofka/bookstore/
│   └── frontend/                          # React 19 + Vite + TS + Tailwind v4 + Biome
│       ├── biome.json
│       ├── vite.config.ts
│       ├── .env.example
│       └── src/
│           ├── app/                       # Shell principal y composición de vistas (App.tsx)
│           ├── features/                  # Módulos del dominio (FSD)
│           │   ├── sedes/
│           │   ├── personas/
│           │   ├── insumos/
│           │   ├── prestamos/
│           │   ├── multas/
│           │   └── aportes/
│           │       ├── components/        # Componentes presentacionales ("dumb")
│           │       ├── hooks/             # Custom hooks (useForm + llamadas a services)
│           │       ├── schemas/           # Esquemas Zod
│           │       ├── services/          # Funciones que consumen apiClient (Axios)
│           │       └── types/             # Tipos TS (inferidos con z.infer o contratos API)
│           └── shared/
│               ├── components/ui/         # Primitivos UI (Button, forms/InputField, forms/SelectField)
│               ├── http/                  # Cliente Axios centralizado (apiClient.ts, apiError.ts)
│               └── validations/           # Validadores Zod reutilizables
```

---

## Convenciones Obligatorias del Frontend

Adaptadas de la arquitectura FSD definida para el proyecto:

1. **HTTP centralizado con Axios:**
   - Toda petición HTTP debe pasar por `src/shared/http/apiClient.ts`.
   - Ningún componente puede llamar a `axios` o `fetch` directamente; los componentes consumen hooks y los hooks llaman a funciones en `features/<feature>/services/`.
   - El interceptor de respuesta normaliza errores del backend en `ApiError` (incluyendo `status`, `message` y `rule`, ej. `"R1"`).
2. **Formularios desacoplados (React Hook Form + Zod):**
   - Cada formulario define su esquema en `features/<feature>/schemas/` y exporta el tipo inferido (`z.infer<typeof ...>`) en `types/`.
   - `useForm` con `zodResolver` y el manejador `onSubmit` viven **siempre** en un custom hook en `features/<feature>/hooks/`.
   - Los componentes de formulario en `components/` son puramente presentacionales: reciben `register`, `handleSubmit`, `onSubmit` y `errors` desde el hook y los enlazan a los primitivos de `shared/components/ui/forms/` (`InputField`, `SelectField`, implementados con `forwardRef`).
3. **Componentes UI sin acoplamiento:**
   - Todo componente en `shared/components/ui/` usa utilidades de Tailwind CSS v4 y recibe props estándar de HTML/React sin conocer entidades de la biblioteca.
4. **Calidad y formato:**
   - Todo el código del frontend debe pasar `pnpm run lint` (Biome) y `pnpm run typecheck` (`tsc -b --noEmit`).

---

## Decisiones Conscientes y Limitaciones Conocidas

- **Sin pruebas automatizadas en el frontend (decisión consciente):** `apps/frontend` no incluye suite de pruebas unitarias ni E2E. Es una decisión deliberada porque el frontend funciona únicamente como visor/interfaz demostrativa sobre la API, mientras que el foco pedagógico y toda la verificación automatizada del POC se concentran en el backend (`EscenariosNegocioTest` y `ViolacionesPooEvidenciaTest`). La calidad básica del frontend se valida con `pnpm run lint`, `pnpm run typecheck` y `pnpm run build`.
- **Uso de `LocalDateTime.now()` sin reloj inyectable (limitación conocida):** `BibliotecaService` invoca directamente `LocalDateTime.now()` en `listarPrestamos`, `registrarPrestamo` (cuando no llega `fechaPrestamo`), `registrarDevolucion` (cuando no llega `fechaDevolucion`), `pagarMulta` y `registrarAporte`, en lugar de recibir un `Clock` inyectable. Esto dificulta controlar la hora exacta en pruebas de pagos, aportes o consultas de retraso sin pasar fechas explícitas; se mantiene así intencionalmente como parte del diseño acoplado del POC.

---

## Comandos de Ejecución Local

### Requisitos previos
- **Java 25 LTS** (si no está instalado: `mise install` en la raíz del repo, o `brew install openjdk@25`).
- **Node 24 LTS** y **pnpm 12**.

### Backend
```bash
cd apps/backend
./mvnw spring-boot:run
# Pruebas unitarias / integración
./mvnw test
```

### Frontend
```bash
cd apps/frontend
pnpm install
pnpm run dev        # http://localhost:5173
pnpm run lint       # Biome check
pnpm run typecheck  # TypeScript strict check
pnpm run build      # Build de producción
```
