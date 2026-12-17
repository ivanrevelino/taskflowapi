# TaskFlowAPI

A REST API for organizing projects and team tasks. It includes JWT authentication, role-based permissions, project invitations, nested task comments, a task leaderboard, and AI-powered task summaries and explanations.

## Features

- User registration, login, and JWT refresh.
- Project and membership management with `OWNER`, `ADMIN`, and `MEMBER` roles.
- Project invitations with accept and reject actions.
- Task creation, updates, assignment, and completion.
- Task comments and replies.
- Leaderboards for completed tasks by time period.
- AI-generated task summaries and explanations using Google Gemini.
- Interactive API documentation with Swagger UI and OpenAPI.

## Technology Stack

- Java 21 and Spring Boot 4
- Spring Web MVC, Spring Security, and Spring Data JPA
- PostgreSQL and Flyway
- JWT, MapStruct, and Lombok
- SpringDoc OpenAPI
- Docker and Docker Compose
- Google GenAI SDK

## Prerequisites

- Java 21
- Docker with Docker Compose
- A Google Gemini API key for the AI features

The repository includes the Maven Wrapper (`mvnw`/`mvnw.cmd`), so installing Maven separately is optional.

## Setup and Configuration

Clone the repository:

```bash
git clone https://github.com/ivanrevelino/taskflowapi.git
cd taskflowapi
```

Create a local environment file:

```bash
cp .env.example .env
```

In Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Configure these variables in `.env`:

| Variable | Description |
| --- | --- |
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USERNAME` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |
| `JWT_SECRET` | Secret used to sign JWTs |
| `API_KEY` | Google Gemini API key used by the AI features |

### Run the application locally

To run the API on your machine and PostgreSQL in a container, set `DB_URL` to `jdbc:postgresql://localhost:5432/taskflow_db`. Then start the database:

```bash
docker compose up -d postgres
```

Start the application:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The API will be available at `http://localhost:8080`. Flyway applies database migrations during startup.

### Run the API and database with Docker Compose

When the API also runs in a container, set `DB_URL` to `jdbc:postgresql://postgres:5432/taskflow_db`. The `postgres` hostname is the Compose service name.

```bash
docker compose up --build -d
```

View the API logs:

```bash
docker compose logs -f api
```

Stop the services:

```bash
docker compose down
```

The database uses the persistent `taskflow_postgres_data` volume, so stopping the containers does not remove its data.

## Authentication

Authentication endpoints (`/api/v1/auth/**`) are public. All other endpoints require an access token in the request header:

```http
Authorization: Bearer <accessToken>
```

### Register an account

```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "name": "Sam Member",
  "username": "member01",
  "password": "P@ssw0rd"
}
```

### Log in

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "member01",
  "password": "P@ssw0rd"
}
```

The response contains `accessToken` and `refreshToken`. Use the `accessToken` to access protected endpoints.

### Refresh an access token

```http
POST /api/v1/auth/refresh
Content-Type: application/json

{
  "token": "<refreshToken>"
}
```

## API Endpoints

All paths below include the `/api/v1` prefix. See Swagger for complete parameter, request, response, and error details.

| Resource | Endpoints |
| --- | --- |
| Authentication | `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh` |
| Users | `GET /users/me`, `PATCH /users/me/update/password`, `PATCH /users/me/update/username`, `GET /users/search?username={username}` |
| Projects | `GET /projects/me`, `GET /projects/me/owned`, `POST /projects`, `GET /projects/{id}`, `PUT /projects/{id}`, `DELETE /projects/{id}` |
| Members | `POST /projects/{projectId}/members`, `GET /projects/{projectId}/members`, `DELETE /projects/{projectId}/members/{memberId}`, `PATCH /projects/{projectId}/members/{memberId}/position`, `DELETE /projects/{projectId}/members/leave` |
| Invitations | `GET /me/invites`, `GET /projects/{projectId}/invites`, `POST /projects/{projectId}/invites`, `PATCH /me/invites/{inviteId}/accept`, `PATCH /me/invites/{inviteId}/reject` |
| Tasks | `GET/POST /projects/{projectId}/tasks`, `GET /projects/{projectId}/tasks/filter?status={status}`, `PUT/DELETE /projects/{projectId}/tasks/{taskId}`, `PATCH /projects/{projectId}/tasks/{taskId}/complete`, `PATCH /projects/{projectId}/tasks/{taskId}/claim`, `PATCH /projects/{projectId}/tasks/{taskId}/release`, `POST /projects/{projectId}/tasks/{taskId}/summarize`, `POST /projects/{projectId}/tasks/{taskId}/explain` |
| Comments | `GET/POST /projects/{projectId}/tasks/{taskId}/comments`, `POST /projects/{projectId}/tasks/{taskId}/comments/{commentId}/reply`, `PUT/DELETE /projects/{projectId}/tasks/{taskId}/comments/{commentId}` |
| AI | `POST /ai` |
| Leaderboard | `GET /projects/{projectId}/leaderboard?period={period}` |

Task statuses are `TO_DO`, `IN_PROGRESS`, and `COMPLETED`. Leaderboard periods are `WEEKLY`, `MONTHLY`, and `ALL_TIME`. Paginated endpoints accept Spring's standard `page`, `size`, and `sort` parameters.

### Create a project

```http
POST /api/v1/projects
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "name": "Website redesign",
  "description": "Plan and deliver the company's new website."
}
```

### Create a task

```http
POST /api/v1/projects/1/tasks
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "title": "Implement the login page",
  "description": "Build and test the responsive login page."
}
```

## Swagger Documentation

With the application running, open:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

In Swagger UI, select **Authorize** and enter the `accessToken` to try protected endpoints.

## Tests and Build

Run the tests:

```bash
./mvnw test
```

On Windows:

```powershell
.\mvnw.cmd test
```

Build the package:

```bash
./mvnw clean package
```

The JAR is generated at `target/taskflowapi-0.0.1-SNAPSHOT.jar`.

## CI and Docker Build

GitHub Actions runs separate workflows on pushes and pull requests targeting `main` or `master`:

- **CI** (`.github/workflows/ci.yml`): compiles the project and runs the tests.
- **Docker Build** (`.github/workflows/docker-build.yml`): builds the `taskflowapi:ci` image. It verifies the image build but does not publish the image to a registry.

## Author

Ivan Revelino — [@ivanrevelino](https://github.com/ivanrevelino)
