# Change Over Control

Industrial production line management system for SMT (Surface Mount Technology) changeover processes.

Monorepo with two independent subprojects:

| Subproject | Stack | Path |
|------------|-------|------|
| Backend | Spring Boot 3.5, Java 21, Maven | [`changeovercontrol-backend/`](changeovercontrol-backend/) |
| Frontend | Angular 20, TypeScript 5.8, npm | [`changeovercontrol-frontend/`](changeovercontrol-frontend/) |

See [CLAUDE.md](CLAUDE.md) for architecture, commands, and configuration details.

## Quick start

```bash
# Backend (requires SQL Server and MinIO)
cd changeovercontrol-backend
mvn spring-boot:run

# Frontend
cd changeovercontrol-frontend
npm install
npm start
```
