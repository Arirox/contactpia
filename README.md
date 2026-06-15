# ContactPia — Backend API

Spring Boot 3 (Java 17) REST API for managing contacts, with JWT authentication,
role-based access control, Redis-backed security features, and a Postgres datastore.

## Features

- **Auth**: signup / login / logout / refresh with short-lived **access tokens** and
  rotating **refresh tokens** (refresh jti tracked in Redis, revoked on rotation/logout).
- **Security**: per-IP **rate limiting** and **account lockout** (Redis), **RBAC**
  (`USER` / `ADMIN`), security headers (HSTS/CSP/frame-options), strict CORS, request
  validation + sanitization, and sanitized error responses (no stack traces leak).
- **Contacts**: full CRUD scoped per user, search/filter (name, email, phone, company),
  favorites, tags (AND filtering), pagination + whitelisted sorting, Redis caching.
- **Ops / scale**: Flyway migrations, tuned HikariCP pool, Spring Boot **Actuator**
  (health/metrics/prometheus), graceful shutdown, **OpenAPI/Swagger UI**, request-id
  (MDC) structured logging, and a multi-stage **Dockerfile** + **docker-compose**.

## API (base path `/api/v1`)

| Method | Path | Auth | Description |
| ------ | ---- | ---- | ----------- |
| POST | `/auth/signup` | – | Register, returns tokens |
| POST | `/auth/login` | – | Login, returns tokens |
| POST | `/auth/refresh` | – | Rotate refresh token |
| POST | `/auth/logout` | – | Revoke refresh token |
| GET  | `/auth/me` | ✓ | Current user |
| GET  | `/contacts` | ✓ | List/search (`search,name,email,phone,favorite,tag,page,size,sort`) |
| POST | `/contacts` | ✓ | Create |
| GET/PUT/DELETE | `/contacts/{id}` | ✓ | Read / update / delete |
| PATCH | `/contacts/{id}/favorite?value=` | ✓ | Toggle favorite |
| GET | `/admin/users` | ADMIN | List users |
| PATCH | `/admin/users/{id}/lock?locked=` | ADMIN | Lock / unlock |
| PATCH | `/admin/users/{id}/role` | ADMIN | Change role |

Swagger UI: `/swagger-ui.html` · Health: `/actuator/health`

## Running locally

Requires Postgres + Redis. Easiest path:

```bash
docker compose up -d postgres redis      # or run your own Postgres/Redis
export SPRING_PROFILES_ACTIVE=local
mvn spring-boot:run                       # serves on :8080
```

Or run everything (app + db + redis) in containers:

```bash
docker compose up --build
```

Configuration is environment-driven — see `.env.example`. For production (e.g. Supabase
Postgres) set `DATABASE_URL` with `?sslmode=require`, and provide strong, distinct
`JWT_ACCESS_SECRET` / `JWT_REFRESH_SECRET` (>= 32 chars each).

## Tests

```bash
mvn verify
```

Integration tests (auth, contacts, admin/RBAC) run against a local Postgres + Redis via
the `test` profile (see `src/test/resources/application-test.yml`).

## Tech stack

Spring Boot 3.3, Spring Security, Spring Data JPA, Flyway, Redis (Spring Cache + token/
rate-limit store), jjwt, springdoc-openapi, PostgreSQL.
