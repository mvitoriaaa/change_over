# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**Change Over Control** is an industrial production line management system for SMT (Surface Mount Technology) changeover processes, developed for Foxconn. It is a monorepo with two independent subprojects:

- `changeovercontrol-backend/` — Spring Boot 3.5.0, Java 21, Maven
- `changeovercontrol-frontend/` — Angular 20, TypeScript 5.8.2, npm

---

## Backend

### Commands

```bash
# Run locally (requires SQL Server and MinIO running separately)
cd changeovercontrol-backend
mvn spring-boot:run

# Full dev stack via Docker (recommended)
docker-compose -f changeovercontrol-backend/docker-compose.backend.dev.yml up

# Build JAR
mvn clean package -DskipTests

# Run all tests
mvn test

# Run a single test class
mvn test -Dtest=ChecklistServiceTest

# Run a single test method
mvn test -Dtest=ChecklistServiceTest#methodName
```

### Ports (Docker dev)
| Service    | Host Port |
|------------|-----------|
| Backend API | `8083` (maps to container `8080`) |
| SQL Server | `1432` |
| MinIO API  | `8000` |
| MinIO UI   | `8001` |
| Prometheus | `9090` |
| Grafana    | `3000` |

### Configuration Profiles
- `dev` — active by default in `application.properties`; no separate `application-dev.properties` file exists (configured via Docker environment variables)
- `prod` — `application-prod.properties` disables SQL DDL auto, reduces log verbosity
- `test` — `application-test.properties` for integration tests

Secrets (DB password, JWT secret, MinIO credentials) are injected via environment variables in Docker and never stored in property files. The base file `application.properties` is safe to commit.

### Architecture

Layered: `Controller → Service → Repository (Spring Data JPA)`.

**Key packages** under `com.foxconn.smtchangeover`:
- `controller/` — REST controllers, each with a corresponding interface in `controller/interfaces/`
- `service/` — All business logic; ~45 services
- `model/` — JPA entities; all audited with Hibernate Envers
- `dto/` — DTOs organized by domain subdirectory (`/checklist`, `/workOrder`, `/assembly`, etc.)
- `repository/` — Spring Data repositories with custom Specifications for dynamic filtering
- `security/` — `JwtAuthFilter`, `JwtTokenProvider`, `SecurityConfig` (role hierarchy, method-level security)
- `config/` — `WebSocketConfig` (STOMP at `/ws`), `MinIOConfig`, `PdfQueueConfig`, `SwaggerConfig`
- `audit/` — Custom Hibernate Envers revision entity, history formatters; audit tables are named `<entity>_history`
- `event/` — Domain events and listeners for decoupled processing (checklist, assembly, work order changes)
- `exceptions/` — Custom exception hierarchy with a global handler using the strategy pattern

**Notable cross-cutting concerns:**
- All entities track full modification history via Hibernate Envers (`global_with_modified_flag=true`). History tables are auto-generated with `_history` suffix.
- Timezone is `America/Manaus` (UTC-4) across the entire stack.
- PDF generation runs through an async queue (`PdfQueueConfig`) with configurable concurrency (`app.pdf.max-concurrent-generations`).
- WhatsApp notifications go through WAHA (self-hosted API) with a circuit breaker (`WahaCircuitBreakerService`) that tracks hourly rate limits and suspends sending when thresholds are exceeded.
- Swagger UI: `http://localhost:8083/swagger-ui.html`

### Database Migrations
Managed by Liquibase. Master changelog: `src/main/resources/db/changelog/db.changelog-master.xml`. Individual changelogs are organized by date and domain. Seed data (admin user, departments, roles, permissions) is included in migrations.

---

## Frontend

### Commands

```bash
cd changeovercontrol-frontend

npm install

# Dev server (binds to 0.0.0.0:4200)
npm start

# Production build → dist/change-over-control/
npm run build

# Run all tests (Karma/Jasmine, opens browser)
npm test

# Run tests in CI (no browser, single run)
npm run test:ci

# Generate Compodoc documentation
npm run compodoc:build
```

### Environment Configuration
- `src/environments/environment.development.ts` — dev API at `http://localhost:8082/api`, WebSocket at `ws://localhost:8082/ws`
- `src/environments/environment.ts` — production uses relative paths `/api` and `/ws`

### Architecture

All components are **standalone** (no NgModules). Angular Signals are used for reactive state.

**Key directories** under `src/app`:
- `pages/` — Feature pages, nested under `change-over-control/` route (all protected by `mainAuthGuard`)
- `services/` — One service per domain; HTTP calls use `lastValueFrom()` to convert Observables to Promises
- `components/` — Reusable components (table, button, modals, filters)
- `shared/` — Cross-cutting: breadcrumb, page header, toast, pipes, validators, WebSocket client

**Routing & Authorization:**
- Three guards: `loginAuthGuard` (redirect logged-in users away from login), `mainAuthGuard` (require authentication), `routeAuthGuard` (check roles from `data.roles` on the route)
- Role naming convention: `{LEVEL}_{FEATURE}`, e.g., `OPERATOR_CHECKLIST_MANAGEMENT`, `MANAGER_PRODUCTS`
- All protected routes are children of `change-over-control/`

**Real-time:**
- WebSocket connection managed in `shared/` via SockJS + STOMP
- `checklist-connection.ts` handles subscription to checklist execution updates
- Notifications via `notification-service.ts`

**UI Stack:**
- **PrimeNG 20** — primary component library
- **Angular Material 20** — used for sidenav and some form elements
- **PrimeFlex** — utility CSS grid
- **ngx-echarts** — charts
- **ngx-translate** — i18n (Portuguese/English)

**HTTP layer:**
- `auth.interceptor.ts` — attaches JWT Bearer token to all requests
- Centralized error handling in the interceptor

---

## Auth Flow

1. `POST /api/auth/login` → returns JWT
2. Frontend stores token and attaches it via `auth.interceptor.ts`
3. Backend validates via `JwtAuthFilter` on every request
4. Role-based access enforced both at the route guard level (frontend) and at the method level via `@PreAuthorize` annotations (backend)

---

## Docker Infrastructure

All services are defined with a `base.docker-compose.yml` extended by environment-specific files. The dev stack includes SQL Server, MinIO, Prometheus, and Grafana alongside the backend. The frontend has its own separate Docker Compose files for prod and test.
