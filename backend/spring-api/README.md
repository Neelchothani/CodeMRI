# CodeMRI Spring Boot Backend

Central REST orchestrator connecting the Next.js dashboard, PostgreSQL database, and Python FastAPI analysis engine.

## Environment Variables

Configured in `src/main/resources/application.yml` (never hardcode credentials):

- `SPRING_SERVER_PORT` (default `8080`)
- `SPRING_DATASOURCE_URL` (e.g. `jdbc:postgresql://localhost:5432/codemri`)
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SPRING_JPA_HIBERNATE_DDL_AUTO` (default `update`)
- `CORS_ALLOWED_ORIGINS` (default `http://localhost:3000`)
- `ANALYSIS_ENGINE_BASE_URL` (default `http://localhost:8000`)

## Run Locally

```bash
cd backend/spring-api
mvn spring-boot:run
```

## Run Tests

```bash
mvn test
```
