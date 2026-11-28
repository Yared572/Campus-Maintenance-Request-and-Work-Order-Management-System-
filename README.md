# Campus Maintenance Request and Work Order Management System

Multi-module Java project based on the supplied development algorithm. It includes a Spring REST server, a JavaFX desktop client, role-based authentication, photo-supported maintenance requests, duplicate detection, request review and information follow-up, technician workflow, supervisor verification, history and summary reporting.

## Requirements

- JDK 25 (JavaFX 27 requires Java 25+)
- Maven 3.9+
- MySQL 8 for deployment (optional for local development)

## Run locally

From the repository root, build the server and its dependent modules:

```powershell
mvn -pl maintenance-server -am -DskipTests package
cd maintenance-server
java -jar target/maintenance-server-1.0.0-exec.jar
```

The server defaults to an embedded H2 file database at `maintenance-server/data/cmrwms`. It listens on `http://localhost:8080`. A health check is at `/api/health`. Run the JavaFX client in a second terminal from the repository root with `mvn -pl maintenance-presentation javafx:run`. If the server uses another port, set `MAINTENANCE_SERVER_URL` in that terminal first (for example, `set MAINTENANCE_SERVER_URL=http://localhost:8081`). Run only one server at a time against the same H2 database file.

The JavaFX dashboard puts role-filtered navigation on the right. Students and staff can submit requests with photos, check possible duplicates, track their own requests and reply to information requests. Supervisors and administrators can review requests, assign technicians, verify completed work and view reports. Technicians can view assigned work and update its workflow status. The server enforces these role restrictions on the API as well as in the dashboard menu.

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
- `POST /api/requests/duplicates` `{ "title": "Leaking sink", "category": "Plumbing", "building": "Library", "room": "12" }` (student/staff; matches open requests in the same building, room and category)
- `POST /api/requests/{id}/photos` multipart field `files` (student/staff requester; up to 4 JPEG, PNG or GIF photos, 5 MB each); `GET /api/requests/{id}/photos` lists attachments and `/api/requests/{id}/photos/{photoId}` returns one photo
- `POST /api/requests/{id}/review-decision` `{ "action": "APPROVE|REJECT|REQUEST_INFORMATION", "reason": "..." }` (supervisor/admin)
- `POST /api/requests/{id}/information` `{ "text": "..." }` (requester reply when a supervisor asks for more information)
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
