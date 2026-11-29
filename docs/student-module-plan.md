# Two-student module plan

The project is one application with one Spring Boot API and one MySQL database. The two student work areas share authentication, user roles, request IDs, status values, and the existing server architecture. Do not create a second database, duplicate user table, or separate incompatible application.

## Student 1: Maintenance requests and initial review

Student 1 owns the requester-facing flow:

- Student and staff registration and sign-in.
- Request dashboard and request submission.
- Building, room, category, priority, and problem description.
- Problem photographs, duplicate checks, request tracking, and request history.
- Supervisor review: approve, reject, or request more information.
- Requester follow-up when more information is requested.

Most of this flow is implemented in `maintenance-presentation` and `maintenance-server`.

## Student 2: Work orders and maintenance operations

Student 2 owns the technician and completion flow:

- Technician dashboard and assigned work.
- Administrator-created technician accounts with username, trade skills, and calculated availability/workload.
- Assignment of an approved request to a technician.
- In-app notifications when work is assigned and when a technician responds.
- Technician accept/reject response with a reason; rejected work returns to the assignment queue.
- Accept, start, hold, resume, and submit-for-verification actions.
- Supervisor completion verification and reopening work when needed.
- Summary reports and maintenance statistics.

The core handoff and workflow are implemented. The approved request ID is the shared handoff ID. In the current schema, assignment and repair status are stored on `maintenance_requests`; a separate `work_orders` table has not been introduced. This avoids maintaining two competing status records. Add a separate table only if both students agree on its relationship and migration first.

## Shared database contract

| Current table | Shared purpose |
| --- | --- |
| `users` | Accounts for students, staff, technicians, supervisors, and administrators. Role is an enum field, not a separate `roles` table. |
| `maintenance_requests` | Request details, requester, assigned technician, instructions, and workflow status. Its generated ID is the handoff ID. |
| `request_photos` | Student/staff problem photographs attached to a request. |
| `request_history` | Request and workflow status changes, actor, note, and timestamp. |
| `technician_skills` | Trade skills for administrator-created technician accounts; `users.availability` and active assignments determine whether a technician is free. |
| `notifications` | Per-user request and assignment notifications with read state. |

Hibernate creates and updates these tables from the JPA entities. `database/schema.sql` contains the MySQL database setup; it is not a second hand-maintained copy of the application tables.

## Extensions from the proposal

These items are not currently separate features or tables in the application. They can be added as shared follow-up work after agreeing on their API and foreign keys:

- Repair evidence uploads. Current photo attachments cover requester problem photographs.
- Post-repair feedback and a separate activity-log table. Request workflow events already have `request_history`.
- Building, room/location, and maintenance-category lookup tables. These values are currently stored on each maintenance request.
- Separate `work_orders` and `work_order_history` tables. The current request record and `request_history` already carry that workflow.

If these extensions are added, keep `work_orders.request_id` linked to `maintenance_requests.id`, and keep role checks in both the JavaFX menu and Spring API. Public registration must remain limited to student and staff roles; privileged roles must be provisioned by an administrator.

## Suggested eight-week coordination

| Week | Student 1 | Student 2 |
| --- | --- | --- |
| 1 | Agree on request fields and shared role/status contract | Agree on assignment and work-status contract |
| 2 | Request forms and request persistence | Technician and work-order screens |
| 3 | Submission, validation, and duplicate checks | Assignment API and technician queue |
| 4 | Review, requester follow-up, and photos | Repair progress and evidence extension |
| 5 | Request history and information-response checks | Verification, reports, and technician notification checks |
| 6 | Integration and request-flow checks | Integration and assignment-flow checks |
| 7 | Joint API and database integration | Joint API and database integration |
| 8 | Joint end-to-end acceptance and documentation | Joint end-to-end acceptance and documentation |
