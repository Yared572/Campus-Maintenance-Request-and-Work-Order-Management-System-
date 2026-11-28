# Campus Maintenance Request and Work Order Management System

Multi-module Java project based on the supplied development algorithm. It includes a Spring REST server, a JavaFX desktop client, role-based authentication, request review and assignment, technician workflow, supervisor verification, history and summary reporting.

## Requirements

- JDK 25 (JavaFX 27 requires Java 25+)
- Maven 3.9+
- MySQL 8 for deployment (optional for local development)

## Run locally

From the repository root:

```powershell
mvn clean install
mvn -pl maintenance-server spring-boot:run
```

The server defaults to an embedded H2 file database at `maintenance-server/data/cmrwms`. It listens on `http://localhost:8080`. A health check is at `/api/health`. The JavaFX client can run in another terminal with `mvn -pl maintenance-presentation javafx:run`.

Seed development accounts (change these before deployment):

| Role | Username | Password |
| --- | --- | --- |
| Administrator | `admin` | `Admin123!` |
| Supervisor | `supervisor` | `Supervisor123!` |
| Technician | `technician` | `Technician123!` |

Student/staff users can register at `POST /api/auth/register` with JSON fields `username`, `email`, `password` (8+ chars), `fullName`, and optional `role` (`STUDENT` or `STAFF`). Other roles cannot be self-registered.

Forgot-password flow: use **Forgot password?** on the JavaFX sign-in tab, enter the account username, then enter the six-digit code and a new password. In local development the code is printed in the server terminal and expires after 15 minutes. For deployment, connect a verified email delivery service before exposing password reset to users; console codes are only for local development.

## Main API

All endpoints except health and registration use HTTP Basic authentication. Send JSON with `Content-Type: application/json`.

- `GET /api/auth/me`
- `POST /api/auth/password-reset/request` `{ "username": "student1" }` and `POST /api/auth/password-reset/confirm` `{ "username": "student1", "code": "123456", "newPassword": "..." }`
- `GET, POST /api/requests` (a requester sees only their requests; technician sees assigned work; supervisors/admin see all)
- `GET /api/requests/{id}` and `GET /api/requests/{id}/history`
- `POST /api/requests/{id}/review` `{ "approve": true, "reason": "" }` (supervisor/admin)
- `GET /api/technicians` (supervisor/admin)
- `POST /api/requests/{id}/assign` `{ "technicianId": 3, "instructions": "..." }` (supervisor/admin)
- `POST /api/requests/{id}/progress?action=ACCEPT|START|HOLD|RESUME|SUBMIT` `{ "text": "..." }`
- `POST /api/requests/{id}/verify` `{ "approve": true, "reason": "" }` (supervisor/admin)
- `GET /api/reports/summary` (supervisor/admin)

## MySQL

Create a database/user, then launch with `SPRING_PROFILES_ACTIVE=mysql`, `DB_URL`, `DB_USER`, and `DB_PASSWORD`. The app uses environment overrides and JPA schema update. For production, replace the development credentials, use HTTPS, configure managed secrets, and use versioned database migrations before deployment.

## Module layout

- `maintenance-domain`: workflow enums and core types.
- `maintenance-application`: request DTOs/use-case boundary.
- `maintenance-infrastructure`: infrastructure module boundary.
- `maintenance-server`: REST API, persistence, security, business workflow.
- `maintenance-presentation`: JavaFX desktop REST client.
- `database`: database setup notes and index suggestions.
