# Demo POS — Backend

Spring Boot 4.2 REST API (Java 17, MySQL 8) for the demo Point of Sale system.

## Run locally

1. Start MySQL 8 (Windows service `MySQL80`). The `pos_db` schema is created on first start.
2. Create your local settings file. It is git-ignored and must never be committed:
   ```
   cp .env.example .env
   ```
   Fill in `DB_USERNAME`, `DB_PASSWORD` and `APP_JWT_SECRET`. The app reads `.env` from the
   directory it is started in. Real environment variables with the same names override it.

   Available settings:

   | Variable | Required | Default | Notes |
   |---|---|---|---|
   | `APP_JWT_SECRET` | **yes** | — | Base64-encoded key, at least 32 bytes |
   | `DB_USERNAME` | no | `root` | |
   | `DB_PASSWORD` | no | *(empty)* | |
   | `DB_HOST` / `DB_PORT` / `DB_NAME` | no | `localhost` / `3306` / `pos_db` | |
   | `APP_CORS_ORIGINS` | no | `http://localhost:5173` | Comma-separated frontend origins |
   | `APP_SEED_ENABLED` | no | `true` | Create demo data when tables are empty |

   Generate a JWT secret (PowerShell):
   ```powershell
   $env:APP_JWT_SECRET = [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }))
   ```

3. Run the app:
   ```
   ./mvnw spring-boot:run        # Windows PowerShell: .\mvnw.cmd spring-boot:run
   ```
   The API is served at `http://localhost:8080/api`.

## Demo accounts

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |
| `cashier` | `cashier123` | CASHIER |

> **These default passwords are for the demo only. Change them before any real use.**

## Tests

```
./mvnw test                               # all tests
./mvnw test -Dtest=AuthAndUserApiTest     # one class
```

Tests use an in-memory H2 database (`src/test/resources/application-test.properties`), so MySQL is not needed.

## Documentation

The functional spec and architecture are in `../docs/spec.md` and `../docs/architecture.md`.
