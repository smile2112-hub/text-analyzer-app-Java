# Text Analyzer

A full-stack app that lets an authenticated user submit ten short texts, get one combined AI analysis of up to 100 words, and revisit previous submissions.

## Stack

- Java 21 and Spring Boot REST API
- React 19 with Vite
- PostgreSQL (Neon in production), Flyway migrations, and Spring Data JPA
- Gemini API for the combined analysis
- HttpOnly, SameSite-strict JWT cookie authentication
- Springdoc OpenAPI / Swagger UI

## Requirements

- Java 21
- Node.js 20+
- PostgreSQL database or a Neon database
- A rotated Gemini API key

## Local setup

1. Copy `.env.example` to `.env`.
2. Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`. Use a JDBC URL such as `jdbc:postgresql://HOST/DATABASE?sslmode=require`.
3. Set `GEMINI_API_KEY` to a newly rotated key. The default model is `gemini-3.5-flash-lite`. Generate a JWT key in PowerShell:

   ```powershell
   $bytes = New-Object byte[] 32
   [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   ```

   Put the generated value in `JWT_SECRET`. Keep `.env` private; it is ignored by Git.
4. Start the API from the project root:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Flyway creates the tables on first start. The API listens on port 8080.
5. In another terminal:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

   Open the Vite URL printed in the terminal. The development server proxies `/api` requests to Spring Boot.

## API documentation

With the API running, open [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html). Sign in or create an account to establish the HttpOnly cookie, then try the protected submission endpoints in the same browser.

### Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/auth/signup` | Create an account and sign in |
| `POST` | `/api/auth/login` | Sign in |
| `POST` | `/api/auth/logout` | Clear the session cookie |
| `GET` | `/api/auth/me` | Get the current account |
| `POST` | `/api/submissions` | Validate ten texts, analyze, and save |
| `GET` | `/api/submissions` | List the current user's 25 latest analyses |
| `GET` | `/api/submissions/{id}` | Read a submission and its ten texts |

Each submitted text must contain 150–250 whitespace-separated words. The backend checks this independently of the UI. The generated analysis is also trimmed in application code to no more than 100 whitespace-separated words before it is stored.

## Database design

```text
users (1) ────< submissions (1) ────< submission_items
                       │
                       └─────────── analyses (one per submission)
```

- `users`: unique normalized email, BCrypt password hash, creation time.
- `submissions`: owner and creation time.
- `submission_items`: text, word count, and positions 1–10; unique per submission and position.
- `analyses`: one combined result per submission, model name, timestamp, and a database check that enforces the 100-word count ceiling.

The schema and constraints are maintained in `src/main/resources/db/migration/V1__create_schema.sql`. The API only returns a user's own submissions.

## Deploy on Neon and Render

### Neon

1. Create a Neon project and database.
2. Create or reset the database password after rotating the credential shown in the shared screenshot.
3. Copy the connection details from Neon. Set the JDBC URL to `jdbc:postgresql://<Neon-host>/<database>?sslmode=require`; enter the Neon username and password separately in Render. The pooled endpoint is suitable for the app's small Hikari connection pool.

### Render

1. Push this project to a Git provider account you control. Do not commit `.env` or paste credentials into source files.
2. In Render, create a **Blueprint** from the repository. `render.yaml` configures one Docker web service. Alternatively, create a web service using the root `Dockerfile`.
3. Add the values for `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `GEMINI_API_KEY`, and `JWT_SECRET` in the Render dashboard. Use a newly rotated Gemini key, `GEMINI_MODEL=gemini-3.5-flash-lite`, and a new random Base64 JWT secret.
4. Keep `COOKIE_SECURE=true` in production. Render provides the `PORT` environment variable; the app uses it automatically.
5. Wait for the service health check at `/actuator/health` to pass. The React build is packaged into the Spring Boot application and served from the same origin.

The first production start applies the Flyway migration to Neon. Free Render services may sleep while idle, so the first request after a pause can take longer. Never share credentials in screenshots, source code, issue trackers, or chat.

## Tests and build

```powershell
.\mvnw.cmd test
cd frontend
npm test
npm run build
```

The Java test suite uses Mockito for isolated service tests and a mocked Gemini provider in the H2-backed API integration test. It covers password hashing and login, input limits, the 100-word analysis cap, provider errors, authenticated submission history, record ownership, and OpenAPI availability. The React test checks the ten-input form and that all word-count validations must pass before submission is enabled.

For the production-style Docker build:

```powershell
docker build -t text-analyzer .
```

## Assumptions

- Each text is counted using whitespace-separated words so the UI and backend use the same rule.
- The result is one combined analysis, and source texts are retained for the signed-in user's history.
- Local development uses a PostgreSQL-compatible Neon URL or another PostgreSQL server; credentials are supplied through environment variables.
