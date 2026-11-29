# Campus Maintenance Request and Work Order Management System

Multi-module Java project for campus maintenance. It includes a Spring REST server, a JavaFX desktop client, role-based authentication, photo-supported maintenance requests, duplicate detection, request review and information follow-up, technician workflow, supervisor verification, history and summary reporting.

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

The JavaFX dashboard uses role-filtered navigation on the left. All signed-in roles can see request details and history. Students and staff can submit requests with photos and reply to information requests. Supervisors can review requests, assign technicians, verify completed work and view reports. Administrators can create technicians with trade skills, see availability, assign eligible technicians, and access all workflow actions. Technicians receive in-app assignment notifications and can accept or reject work. The server enforces write permissions on the API as well as in the dashboard. See [the student module plan](docs/student-module-plan.md) for the current responsibility split and database handoff.

Seed development accounts (change these before deployment):

| Role | Username | Password |
| --- | --- | --- |
| Administrator | `admin` | `Admin123!` |
| Supervisor | `supervisor` | `Supervisor123!` |
| Technician | `technician` | `Technician123!` |

Student/staff users can register at `POST /api/auth/register` with JSON fields `username`, `email`, `password` (8+ chars), `fullName`, and optional `role` (`STUDENT` or `STAFF`). Other roles cannot be self-registered.

Administrators create technician accounts from **Add technician** in the dashboard or `POST /api/admin/technicians` with `username`, `email`, `password`, `fullName`, and `skills` (for example `['Electrical']`). Technicians sign in with that username or email and the initial password set by the administrator; this is separate from the MySQL password. Admins can reset a technician password from **Technician roster**. Assignment only offers free technicians and the server checks that the skill matches the request category. `GET /api/notifications` lists a signed-in user's notices; `POST /api/notifications/{id}/read` marks one read. Request history includes `actorId` so the interface can show which user submitted each message or workflow event. Request rows include the requester username and user ID.

Forgot-password flow: use **Forgot password?** on the JavaFX sign-in tab, enter the account username, then enter the six-digit code and a new password. In local development the code is printed in the server terminal and expires after 15 minutes. For deployment, connect a verified email delivery service before exposing password reset to users; console codes are only for local development.

## Main API

All endpoints except health and registration use HTTP Basic authentication. Send JSON with `Content-Type: application/json`.

- `GET /api/auth/me`
- `POST /api/requests/duplicates` `{ "title": "Leaking sink", "category": "Plumbing", "building": "Library", "room": "12" }` (student/staff; matches open requests in the same building, room and category)
- `POST /api/requests/{id}/photos` multipart field `files` (request owner or admin; up to 4 JPEG, PNG or GIF photos, 5 MB each); authenticated roles can view request attachments and problem details
- `POST /api/requests/{id}/review-decision` `{ "action": "APPROVE|REJECT|REQUEST_INFORMATION", "reason": "..." }` (supervisor/admin)
- `POST /api/requests/{id}/information` `{ "text": "..." }` (requester reply when a supervisor asks for more information)
- `POST /api/auth/password-reset/request` `{ "username": "student1" }` and `POST /api/auth/password-reset/confirm` `{ "username": "student1", "code": "123456", "newPassword": "..." }`
- `GET, POST /api/requests` (all authenticated roles can view all requests; creating requests is limited to students, staff, and administrators)
- `GET /api/requests/{id}` and `GET /api/requests/{id}/history`
- `POST /api/requests/{id}/review` `{ "approve": true, "reason": "" }` (supervisor/admin)
- `GET /api/technicians` (supervisor/admin)
- `POST /api/requests/{id}/assign` `{ "technicianId": 3, "instructions": "..." }` (supervisor/admin)
- `POST /api/requests/{id}/progress?action=ACCEPT|REJECT|START|HOLD|RESUME|SUBMIT` `{ "text": "..." }` (assigned technician or admin; rejection requires a reason)
- `POST /api/requests/{id}/verify` `{ "approve": true, "reason": "" }` (supervisor/admin)
- `GET /api/reports/summary` (supervisor/admin)

## MySQL

MySQL 8 is supported through the `mysql` Spring profile. Create the application database and a dedicated account from an administrator MySQL session (replace the example password with a strong local secret):

```sql
CREATE DATABASE IF NOT EXISTS campus_maintenance CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'cmrwms'@'localhost' IDENTIFIED BY 'REPLACE_WITH_A_STRONG_PASSWORD';
GRANT ALL PRIVILEGES ON campus_maintenance.* TO 'cmrwms'@'localhost';
```

Then, in PowerShell from `maintenance-server`, configure the connection and start the server:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'mysql'
$env:DB_URL = 'jdbc:mysql://localhost:3306/campus_maintenance?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:DB_USER = 'cmrwms'
$env:DB_PASSWORD = 'your chosen password'
java -jar target/maintenance-server-1.0.0-exec.jar
```

The MySQL profile requires `DB_USER` and `DB_PASSWORD`; it does not silently fall back to sample credentials. Hibernate creates/updates tables at startup. The default profile remains the local H2 file database described above. For production, use managed secrets, HTTPS, and versioned database migrations.

## Module layout

- `maintenance-domain`: workflow enums and core types.
- `maintenance-application`: request DTOs/use-case boundary.
- `maintenance-infrastructure`: infrastructure module boundary.
- `maintenance-server`: REST API, persistence, security, business workflow.
- `maintenance-presentation`: JavaFX desktop REST client.
- `database`: database setup notes and index suggestions.
