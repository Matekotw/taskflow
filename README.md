# TaskFlow

[![CI](https://github.com/Matekotw/taskflow/actions/workflows/ci.yml/badge.svg)](https://github.com/Matekotw/taskflow/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-336791)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

REST API for managing projects and tasks in small teams. Users register, log in with JWT, create projects, invite members and track tasks with status, priority, due date and assignee.

Built as a portfolio project to practice a clean, layered Spring Boot backend.

![Swagger UI of the TaskFlow API](docs/swagger-ui.jpg)

## Features

- Registration and login with **JWT** (passwords hashed with **BCrypt**)
- Projects: create, list, view, edit, delete
- Project members with roles **OWNER** and **MEMBER**
  - only the owner can edit or delete the project and manage members
  - only members can see the project and its tasks
- Tasks: create, edit, delete, change status (`TODO`, `IN_PROGRESS`, `DONE`) and priority (`LOW`, `MEDIUM`, `HIGH`), assign to a project member
- Input validation and consistent error responses in **RFC 9457 Problem Details** format
- Database schema versioned with **Flyway**
- Interactive API documentation with **Swagger UI**

> Error messages returned by the API are in Polish (e.g. `"Projekt nie istnieje"`).

## Tech stack

Java 21 · Spring Boot 4 · Spring Web · Spring Data JPA (Hibernate) · Spring Security (OAuth2 Resource Server, JWT) · PostgreSQL 17 · Flyway · Bean Validation · springdoc-openapi · JUnit 5 · Mockito · Maven · Docker · GitHub Actions

## Architecture

```
HTTP request
   │
   ▼
Spring Security filter ── validates the JWT, rejects missing or invalid tokens (401)
   │
   ▼
Controller ── maps the URL, validates the request body, returns DTOs
   │
   ▼
Service ── business rules, permission checks (member / owner), transactions
   │
   ▼
Repository ── Spring Data JPA queries
   │
   ▼
PostgreSQL ── schema managed by Flyway migrations
```

Errors thrown anywhere in this chain are turned into one consistent JSON format by a global exception handler.

## Key design decisions

- **DTOs instead of entities in responses**: the API never exposes JPA entities, so internal fields (like password hashes) cannot leak and the database model can change without breaking clients.
- **Stateless JWT authentication**: the server keeps no sessions; the user id is read from the signed token on every request.
- **Access checks in one place**: `ProjectAccessService` decides who is a member and who is the owner, so every service applies the same rules.
- **`open-in-view` disabled**: all database work happens inside service transactions, which makes queries predictable.
- **No N+1 queries**: lists that need related data use `join fetch` to load it in a single query.
- **Database cascades**: deleting a project removes its tasks and memberships in PostgreSQL (`ON DELETE CASCADE`) instead of in Java code.
- **Secrets outside the repository**: passwords and the JWT key come from environment variables or a local `.env` file.

## Running with Docker

Requirements: [Docker Desktop](https://www.docker.com/products/docker-desktop/).

1. Create a `.env` file with your secrets (it is ignored by Git):

   ```bash
   cp .env.example .env
   ```

   Then set your own values for `DB_PASSWORD` and `JWT_SECRET` (at least 32 characters).

2. Start the application and the database:

   ```bash
   docker compose up --build
   ```

3. Open Swagger UI: <http://localhost:8080/swagger-ui.html>

## Running locally (for development)

Requirements: Java 21 and Docker.

```bash
docker compose up -d postgres
./mvnw spring-boot:run
```

On Windows use `.\mvnw.cmd spring-boot:run`. The application reads the same `.env` file and connects to the database on `localhost:5433`.

## Configuration

| Variable | Description | Default |
|---|---|---|
| `DB_URL` | JDBC URL of the database | `jdbc:postgresql://localhost:5433/taskflow` |
| `DB_USERNAME` | Database user | `taskflow` |
| `DB_PASSWORD` | Database password | required |
| `JWT_SECRET` | Key used to sign JWT tokens (min. 32 characters) | required |

## API

All endpoints except `/api/auth/**` require the header `Authorization: Bearer <token>`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Log in and get a JWT token |
| POST | `/api/projects` | Create a project (you become its owner) |
| GET | `/api/projects` | List projects you are a member of |
| GET | `/api/projects/{id}` | Get a project |
| PUT | `/api/projects/{id}` | Update a project (owner) |
| DELETE | `/api/projects/{id}` | Delete a project (owner) |
| POST | `/api/projects/{projectId}/members` | Add a member by username (owner) |
| GET | `/api/projects/{projectId}/members` | List project members |
| DELETE | `/api/projects/{projectId}/members/{userId}` | Remove a member (owner) |
| POST | `/api/projects/{projectId}/tasks` | Create a task |
| GET | `/api/projects/{projectId}/tasks` | List tasks of a project |
| GET | `/api/tasks/{id}` | Get a task |
| PUT | `/api/tasks/{id}` | Update a task |
| DELETE | `/api/tasks/{id}` | Delete a task |
| PATCH | `/api/tasks/{id}/status` | Change task status |
| PATCH | `/api/tasks/{id}/priority` | Change task priority |
| PATCH | `/api/tasks/{id}/assign` | Assign a task to a member (`userId: null` unassigns) |

### Example

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username": "anna", "email": "anna@example.com", "password": "password123"}'

curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "anna", "password": "password123"}'
# → {"token": "eyJhbGciOiJIUzI1NiJ9..."}

curl -X POST http://localhost:8080/api/projects \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name": "Website redesign"}'
```

Example error response:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Nieprawidłowe dane wejściowe",
  "errors": { "name": "nie może być odstępem" }
}
```

## Tests

```bash
./mvnw test
```

- **Service unit tests** (JUnit 5 + Mockito): business rules, permissions, exceptions
- **Controller tests** (`@WebMvcTest` + MockMvc): HTTP status codes, JSON, validation, JWT security

The tests do not need a database or Docker.

## Project structure

```
src/main/java/com/taskflow
├── config       security and OpenAPI configuration
├── controller   REST controllers
├── dto          request and response records
├── entity       JPA entities and enums
├── exception    custom exceptions and global error handler
├── repository   Spring Data JPA repositories
└── service      business logic and access checks
src/main/resources/db/migration   Flyway SQL migrations
```

## Possible improvements

- Integration tests with a real PostgreSQL database using Testcontainers
- Pagination and filtering of tasks
- Refresh tokens

## Author

**Mateusz Kotwicki** · [GitHub](https://github.com/Matekotw) · [LinkedIn](https://www.linkedin.com/in/mateuszkotwicki/)

## License

This project is licensed under the [MIT License](LICENSE).
