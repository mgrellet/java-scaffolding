# java-scaffolding

A starting point for quickly spinning up a REST service with **Spring Boot 4 + Java 21 + PostgreSQL**. It ships with a sample CRUD (`users`), an external API integration (PokeAPI), validation, global error handling and Swagger.

## Stack

| Area | Technology |
| --- | --- |
| Language / build | Java 21, Maven (wrapper included) |
| Framework | Spring Boot 4.1.1 (WebMVC, Data JPA) |
| Database | PostgreSQL 15 (Docker Compose) |
| HTTP client | RestClient |
| Documentation | springdoc-openapi (Swagger UI) |

## Requirements

- JDK 21
- Docker + Docker Compose

## Quick start

```bash
# 1. Start Postgres (db: user, port 5432)
docker compose up -d

# 2. Run the app
./mvnw spring-boot:run
```

- API: <http://localhost:8080/api/v1/users>
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

## Endpoints

| Method | Path | Description | Responses |
| --- | --- | --- | --- |
| `GET` | `/api/v1/users` | List users (paginated) | 200 / 400 |
| `GET` | `/api/v1/users/{id}` | Get a user | 200 / 404 |
| `POST` | `/api/v1/users` | Create a user | 201 / 400 / 409 / 502 |
| `PUT` | `/api/v1/users/{id}` | Update a user | 200 / 400 / 404 / 409 / 502 |
| `DELETE` | `/api/v1/users/{id}` | Delete a user | 204 / 404 |

Example:

```bash
curl -X POST http://localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"John","lastName":"Doe","email":"john.doe@example.com","password":"123456","pokemonIds":[1,4,7]}'
```

### Pagination

`GET /api/v1/users` returns a page instead of a bare array:

```bash
curl 'http://localhost:8080/api/v1/users?page=0&size=20&sort=email,desc'
```

```json
{ "content": [ { "id": 1, "firstName": "John", "...": "..." } ],
  "page": 0, "size": 20, "totalElements": 42, "totalPages": 3 }
```

| Param | Default | Notes |
| --- | --- | --- |
| `page` | `0` | Zero-based |
| `size` | `20` | Capped at `100` |
| `sort` | `id` | `id`, `firstName`, `lastName` or `email`, with optional `,asc` / `,desc`. Other fields return 400 |

Passwords are hashed with BCrypt before being stored and are never returned by the API. On `PUT`, send `password` to change it or omit it to keep the current one (6-20 characters).

Errors are returned as an `ErrorResponse` (`message`, `code`, `timestamp`):

| Status | Code | When |
| --- | --- | --- |
| 400 | `BAD_REQUEST` | Bean validation failed |
| 400 | `POKEMON_NOT_FOUND` | A given pokemon id does not exist in PokeAPI |
| 400 | `INVALID_SORT` | `sort` refers to a field that cannot be sorted by |
| 404 | `USER_NOT_FOUND` | The user does not exist |
| 409 | `EMAIL_ALREADY_EXISTS` | The email is already taken |
| 502 | `EXTERNAL_SERVICE_ERROR` | PokeAPI failed or timed out |
| 500 | `INTERNAL_SERVER_ERROR` | Anything unexpected (details are logged, not returned) |

## Health and monitoring

[Actuator](https://docs.spring.io/spring-boot/reference/actuator/) is enabled. Because there is no authentication yet, only safe endpoints are exposed:

| Endpoint | Profiles | Purpose |
| --- | --- | --- |
| `/actuator/health` | all | Overall status (includes the database) |
| `/actuator/health/liveness`, `/actuator/health/readiness` | all | Kubernetes-style probes; the Docker image's `HEALTHCHECK` uses readiness |
| `/actuator/info` | all | Application info |
| `/actuator/metrics` | `dev` only | JVM and HTTP metrics |

Add more endpoints via `management.endpoints.web.exposure.include`, but protect them first.

## Project structure

```text
src/main/java/com/user
├── config/       # OpenAPI, RestClient, CORS
├── controller/   # REST controllers + GlobalExceptionHandler
├── dto/          # Request/response records (with validation)
├── entity/       # JPA entities (User, Pokemon)
├── exceptions/   # Domain exceptions
├── mapper/       # Entity <-> DTO
├── repository/   # Spring Data JPA
└── service/      # Business logic + PokemonClient (external API)
```

## Configuration

Config lives in `src/main/resources/`: `application.properties` (shared, driven by environment variables) plus one file per profile. The default profile is `dev`; select another with `SPRING_PROFILES_ACTIVE`.

| Variable | Default | Description |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` (SQL logging, debug logs) or `prod` (Swagger off, no SQL logging) |
| `SERVER_PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/user` | Database connection |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / `postgres` | Database credentials |
| `HTTP_CLIENT_CONNECT_TIMEOUT` / `HTTP_CLIENT_READ_TIMEOUT` | `2s` / `5s` | Timeouts for outgoing HTTP calls |
| `POKEAPI_URL` | `https://pokeapi.co/api/v2/pokemon/` | PokeAPI base URL |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated allowed origins |

Copy `.env.example` to `.env` (git-ignored) to customise the Postgres container; `docker compose` reads it automatically. Spring Boot does not read `.env`, so export the variables or set them in your IDE run configuration.

CORS defaults to `http://localhost:5173` (see `CorsConfig`), intended for a Vite/React frontend.

## Tests

```bash
./mvnw test
```

Integration tests need Docker running: they start a throwaway Postgres with [Testcontainers](https://testcontainers.com/) (database `user_test`, never the docker-compose one) and a [WireMock](https://wiremock.org/) server standing in for PokeAPI, so no test touches the real network. Flyway migrations run against that container, so the tests also validate them.

- `support/IntegrationTestBase` boots the app, the container and WireMock, and cleans tables and stubs before each test. Stubs and test data live in the tests themselves.
- `controller/UserControllerIntegrationTest` covers every endpoint, including validation, duplicate emails and PokeAPI failures.

CI (`.github/workflows/ci.yml`) runs on every push to `main` and on every pull request, with two jobs:

- **build:** `./mvnw verify` (compile, tests and Spotless check).
- **docker:** builds the image, starts it against a Postgres service and runs `scripts/smoke-test.sh`, which waits for `/actuator/health/readiness`, creates a user and lists users. It catches problems that only appear in the packaged app with the `prod` profile. You can run the same script locally against any running instance: `scripts/smoke-test.sh http://localhost:8080`.

## Docker

```bash
# Postgres only (default)
docker compose up -d --wait

# Postgres + the app, built from the Dockerfile
docker compose --profile app up --build
```

The image is a multi-stage build (JDK to build, JRE to run), uses layered jars for better caching and runs as a non-root user. It defaults to the `prod` profile (Swagger off); override with `SPRING_PROFILES_ACTIVE`. Pass `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` at runtime, e.g.:

```bash
docker build -t java-scaffolding .
docker run -p 8080:8080 -e DB_URL=jdbc:postgresql://host.docker.internal:5432/user java-scaffolding
```

## Database migrations

Schema changes are managed by [Flyway](https://flywaydb.org/). Migrations live in `src/main/resources/db/migration` and run on startup; Hibernate only validates the schema (`ddl-auto=validate`).

To change the schema, add a new file named `V<next number>__<description>.sql` (e.g. `V2__add_user_phone.sql`). Never edit a migration that has already been applied.

## Code style

Formatting is enforced with [Spotless](https://github.com/diffplug/spotless) (google-java-format, AOSP style: 4-space indent) and `.editorconfig` for editors.

```bash
./mvnw spotless:apply   # format the code
./mvnw spotless:check   # verify only (also runs as part of ./mvnw verify, so CI fails on unformatted code)
```

## Using it as a base for a new project

1. Copy the repo and rename `groupId` / `artifactId` in `pom.xml`.
2. Rename the `com.user` package and `UserApplication`.
3. Replace `User` / `Pokemon` with your own entities; keep `PokemonClient` as the reference for calling an external API (RestClient, timeouts, error mapping, WireMock tests), or delete it if you don't need one.
4. Adjust `application.properties`, `docker-compose.yaml` and `OpenApiConfig`.

## Roadmap

- Authentication (login + JWT) if the API needs to be protected.
