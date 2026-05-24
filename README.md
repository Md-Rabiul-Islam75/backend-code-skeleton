# Liquemix Backend

Spring Boot 3 REST API with Google (Firebase) sign-in for end users, email/password sign-in for admins, PostgreSQL, and Firebase Cloud Storage.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.4 |
| Security | Spring Security + Firebase Admin SDK + JWT |
| Database | PostgreSQL |
| Migrations | Flyway |
| ORM | Spring Data JPA + Hibernate |
| Query | QueryDSL |
| Storage | Firebase Cloud Storage |
| Docs | Springdoc OpenAPI (Swagger UI) |
| Mapping | MapStruct |
| Build | Gradle |
| Container | Docker + Docker Compose |

---

## Authentication

Two login paths, both issue **internal JWTs** (signed with `JWT_SECRET`) so the rest of the app talks to one token format.

- **End users** — `POST /api/v1/auth/google` with a Firebase Google ID token. The server verifies the token with Firebase Admin SDK and issues an access + refresh token pair.
- **Admins** — `POST /api/v1/auth/admin/login` with email + password. Admins are created **only by writing Flyway migrations**; there is no admin registration endpoint. A default admin is seeded on first boot if the `admins` table is empty.

Refresh tokens are returned as an `HttpOnly` cookie (`refresh_token`). Access tokens are returned in the response body. `POST /api/v1/auth/refresh` rotates the pair; `POST /api/v1/auth/logout` clears the cookie.

### Endpoint protection

The API is **public by default** — most endpoints don't require auth. The exceptions:

| Path | Required role |
|---|---|
| `/api/v1/admin/**` | `ADMIN` |
| `/api/v1/users/**` | `ADMIN` |
| `/api/v1/current-user/**` | any authenticated user |
| `/api/v1/files/**` | any authenticated user |

---

## API Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/v1/auth/google` | Public | Google sign-in (Firebase ID token in body) |
| POST | `/api/v1/auth/admin/login` | Public | Admin email + password |
| POST | `/api/v1/auth/refresh` | Public (cookie) | Rotate access + refresh |
| POST | `/api/v1/auth/logout` | Public | Clear refresh cookie |
| GET | `/api/v1/current-user` | USER | Get current user profile |
| PUT | `/api/v1/current-user` | USER | Update profile (first/last name) |
| PUT | `/api/v1/current-user/avatar` | USER | Upload avatar to Firebase Storage |
| GET | `/api/v1/users` | ADMIN | List users (admin only) |

Swagger UI: `http://localhost:8000/swagger-ui/index.html`

---

## Local Setup

### Prerequisites
- Java 17
- Docker + Docker Compose
- Firebase project with service account JSON

### 1. Configure Firebase

[Firebase Console](https://console.firebase.google.com/) → Project Settings → Service Accounts → Generate New Private Key. Save the file as `firebase-service-account.json` in the project root.

### 2. Create `.env`

Copy `.env.example` to `.env` and fill in real values:

```bash
cp .env.example .env
```

### 3. Run

```bash
docker compose up --build -d
```

Or locally:

```bash
./gradlew bootRun
```

---

## Default Admin

On first boot (when `admins` is empty) the app seeds:

- email: `admin@liquemix.local`
- password: `Admin@1234`

**Change this immediately.** To add another admin, write a Flyway migration that inserts a row with a BCrypt-hashed password:

```sql
INSERT INTO admins (first_name, last_name, email, password_hash, is_active)
VALUES ('Jane', 'Doe', 'jane@liquemix.com', '$2a$10$...', TRUE);
```

You can generate the BCrypt hash with any BCrypt tool (cost 10).

---

## Database Migrations

Flyway runs on startup against the schema defined by `DB_SCHEMA`. Migration files live in `src/main/resources/db/migration/`:

```
V1__create_users_table.sql
V2__Create_MediaStorage.sql
V3__create_admins_table.sql
```

Add new migrations as `V4__description.sql`, etc.

---

## Environment Variables

| Variable | Description |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_SCHEMA` | PostgreSQL connection |
| `BUCKET_NAME` | Firebase Storage bucket |
| `FIREBASE_URL` | Firebase storage base URL |
| `GOOGLE_APPLICATION_CREDENTIALS` | Path to service account JSON (inside container) |
| `AVATAR_MAX_SIZE`, `AVATAR_ALLOWED_FORMATS` | Avatar upload constraints |
| `JWT_SECRET` | HS256 signing key (use a long random string in production) |
| `JWT_ACCESS_EXPIRATION` | Access token TTL in ms (default 1 day) |
| `JWT_REFRESH_EXPIRATION` | Refresh token TTL in ms (default 7 days) |
| `COOKIE_SECURE` | `true` in production (HTTPS); `false` for local HTTP dev |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed origins for browser clients |
| `FRONTEND_BASE_URL`, `BACKEND_BASE_URL` | Informational |
| `USER_JOIN_DATE_FORMAT` | Date format used in current-user response |
