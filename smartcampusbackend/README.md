# SmartCampus

SmartCampus is a Spring Boot backend for campus user management and authentication.

## Requirements



- Java 21 Etreprise Edition
- PostgreSQL 18
- Maven Wrapper (included in the repository)


## Database Setup

Create a PostgreSQL database named `smartcampus`:

```sql
CREATE DATABASE smartcampus;
```

The application runs Flyway migrations automatically at startup. Hibernate uses
`ddl-auto: validate`, so the database schema must match the migrations.

## Configuration

Create a `.env` file in the project root. The file is ignored by Git and should
contain local credentials only:

```properties
DB_URL=jdbc:postgresql://localhost:5432/smartcampus
DB_USERNAME=postgres
DB_PASSWORD=your_password
DB_DRIVER=org.postgresql.Driver
SERVER_PORT=8081
SUPERADMIN_NAME=Campus Superadmin
SUPERADMIN_EMAIL=superadmin@smartcampus.ma
SUPERADMIN_PASSWORD=change-this-initial-password
```

Spring Boot imports this file through `src/main/resources/application.yml`.
Environment variables can also be provided directly by the shell or deployment
platform. On startup, the application creates this initial superadmin if the
email is not already in use. The initial password must be changed after login.
Do not use the example password in a deployed environment.

## Run the Application

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

```bash
./mvnw spring-boot:run
```

The API is available at `http://localhost:8081` by default.

## API

### Account provisioning

There is no public registration endpoint. The first superadmin is provisioned at
startup using `SUPERADMIN_NAME`, `SUPERADMIN_EMAIL`, and `SUPERADMIN_PASSWORD`.
An administrator then creates student and teacher accounts with a temporary
password and assigns their role. Only a superadmin can create administrator
accounts. Temporary passwords are hashed and never returned; new accounts must
change the temporary password before using the rest of the application.

Create a student or teacher account:

```http
POST /api/users
Authorization: Bearer <administrator-token>
Content-Type: application/json
```

```json
{
  "fullName": "Test Student",
  "email": "student@smartcampus.ma",
  "temporaryPassword": "Temporary123",
  "role": "STUDENT",
  "clubManager": false
}
```

Only `STUDENT` and `TEACHER` roles can be assigned here. A superadmin creates an
administrator with `POST /api/users/admins` using `fullName`, `email`, and
`temporaryPassword`. This is a protected management operation, not public signup.

On the first login, the user receives a token that can only be used to change
their temporary password or delete their account. Change it with:

```http
PATCH /api/users/me/password
Authorization: Bearer <token>
Content-Type: application/json

{"currentPassword":"Temporary123","newPassword":"NewPassword123"}
```

Administrators can change a user's role with `PATCH /api/users/{id}/role` and
activate or deactivate an account with `PATCH /api/users/{id}/status`:

```http
PATCH /api/users/{id}/status
Authorization: Bearer <administrator-token>
Content-Type: application/json

{"enabled":false}
```

Regular administrators manage student and teacher accounts. Superadmins can
also manage administrator accounts. Disabled users cannot log in, and existing
tokens for disabled accounts are rejected.

### Login

```http
POST /api/auth/login
Content-Type: application/json
```

Example request:

```json
{
	"email": "student@smartcampus.ma",
	"password": "Password123"
}
```

The endpoint returns a signed JWT access token:

```json
{
	"accessToken": "eyJ...",
	"tokenType": "Bearer",
	"expiresIn": 3600000
}
```

Send the token on protected requests with `Authorization: Bearer <token>`.
Configure `JWT_SECRET` with a secret of at least 256 bits in production.
Invalid credentials return `401 Unauthorized`.

### Roles and permissions

The RBAC model has four base roles:

- `STUDENT`: normal student access
- `TEACHER`: teacher access
- `ADMINISTRATOR`: platform administration access
- `SUPERADMIN`: creates and manages administrator accounts

Club management is a separate capability, not a fourth role. A student or
teacher can be marked as a club manager and receives the `CLUB_MANAGER`
authority in addition to their base role. This keeps role checks and club
management permissions composable:

```java
@PreAuthorize("hasRole('TEACHER')")
@PreAuthorize("hasAuthority('CLUB_MANAGER')")
@PreAuthorize("hasAnyRole('TEACHER', 'ADMINISTRATOR')")
```
test sonar
`SUPERADMIN` is a distinct role; it is provisioned from deployment configuration
and cannot be assigned through an account-management request. Administrators
can create `STUDENT` and `TEACHER` accounts. Only superadmins can create
`ADMINISTRATOR` accounts or manage existing administrator accounts. The legacy
`PENDING` role is retained for existing database records but is no longer
available through registration.

```http
PATCH /api/users/{id}/role
Authorization: Bearer <administrator-token>
Content-Type: application/json

{"role":"STUDENT"}
```

Users can delete their own account with `DELETE /api/users/me`. Classrooms
created by a deleted user are retained; their creator fields become null.

### Classrooms

Classroom management is restricted to users with the `ADMINISTRATOR` or
`SUPERADMIN` role.
Supported classroom types are `SPORT`, `LAB`, `REGULAR`, `AMPHI`, and
`THEATRE`. The optional `description` can record intended uses. The optional
`equipment` array accepts the values of `ClassroomEquipment`.
The creator is taken from the authenticated administrator; it cannot be
supplied by the client.

```http
POST   /api/classrooms
GET    /api/classrooms
GET    /api/classrooms/{id}
PUT    /api/classrooms/{id}
DELETE /api/classrooms/{id}
Authorization: Bearer <administrator-token>
Content-Type: application/json
```

Create or update request example:

```json
{
  "name": "F11",
  "department": "IT",
  "type": "REGULAR",
  "capacity": 40,
  "description": "Suitable for lectures and presentations.",
  "equipment": ["PROJECTOR", "WHITEBOARD"]
}
```

All classroom endpoints return `403 Forbidden` for authenticated non-admin
users and `401 Unauthorized` for unauthenticated requests.

### Reservations

The organizer's account determines which classrooms and session lengths are
allowed:

| Organizer | Classroom types | Maximum session | Weekly limit |
| --- | --- | --- | --- |
| Teacher | All types | 4 hours | None |
| Student | `REGULAR` | 2 hours | 2 hours |
| Student club manager | `SPORT`, `REGULAR`, `AMPHI`, `THEATRE` | 2 hours | 6 hours |

If a user is both a teacher and a club manager, the teacher policy applies.
The organizer is automatically an accepted attendee. Student and club-manager
organizers include every other attendee in `attendeeIds`; invitees use their
own weekly allowance only after accepting. Their role's maximum session length
is also checked when they are invited and when they accept.

Create a reservation with an ISO-8601 start and end time:

```http
POST /api/reservations
Authorization: Bearer <token>
Content-Type: application/json

{
  "classroomId": "classroom-uuid",
  "title": "Study session",
  "reason": "Group preparation",
  "startTime": "2030-04-15T10:00:00+01:00",
  "endTime": "2030-04-15T11:30:00+01:00",
  "attendeeIds": ["attendee-uuid"]
}
```

Reservations require administrator approval. Pending and approved reservations
hold the room slot; overlapping reservations in the same room are rejected.
Attendees cannot accept overlapping sessions. Weekly hours are counted by the
reservation's start week in `Africa/Casablanca`; pending invites do not consume
hours, and cancelling or rejecting a reservation releases them.

Users can list their reservations with `GET /api/reservations/mine` and their
invitations with `GET /api/reservations/invitations`. Respond to an invitation
with `PATCH /api/reservations/invitations/{invitationId}` and
`{"status":"ACCEPTED"}` or `{"status":"DECLINED"}`. Administrators review
requests with `GET /api/reservations/pending` and
`PATCH /api/reservations/{id}/decision` using `{"approved":true,"comment":"..."}`.
The organizer can cancel a future reservation with
`PATCH /api/reservations/{id}/cancel`.

Reservation events produce in-app notifications. Use `GET /api/notifications`
for the authenticated inbox, `PATCH /api/notifications/{id}/read` to mark one
read, or `PATCH /api/notifications/read-all` to mark all read. Email and push
notifications are not configured.

### Room outages

Administrators can list and create outages with `GET` and `POST /api/classrooms/{id}/outages`, and remove one with `DELETE /api/classrooms/{id}/outages/{outageId}`. Creation requires offset `startTime`, `endTime`, and `reason`; the end must be in the future. Outages that overlap pending or approved reservations or another outage are rejected. Availability, reservation creation, and moves respect outages.

### Statistics

Administrators see room usage for a period (default: the last 30 days, at most
366 days; `to` is not included):

```http
GET /api/statistics/rooms?from=2030-01-01&to=2030-02-01
GET /api/statistics/rooms.csv?from=2030-01-01&to=2030-02-01
Authorization: Bearer <administrator-token>
```

For each classroom: reserved hours from approved reservations (timetable,
bookings, club meetings and events), split by reservation type. The report also
lists the 10 busiest weekday hours and the 5 least reserved rooms. The CSV export
has the same numbers, one row per classroom.

### Logout

```http
POST /api/auth/logout
Authorization: Bearer <token>
```

Logout returns `204 No Content` and revokes the supplied token. The revoked
token cannot be used for subsequent authenticated requests.

## Tests

### Pre-commit Java linting

Configure the repository hook once after cloning:

```powershell
git config core.hooksPath .githooks
```

Every commit will then run Maven Checkstyle. Run the same check manually with:

```powershell
mvn checkstyle:check
```

The hook requires Git and Maven to be available on `PATH`.

On Windows:

```powershell
.\mvnw.cmd test
```

On Linux or macOS:

```bash
./mvnw test
```

Pull requests also run Maven verification in GitHub Actions against a
PostgreSQL 18 service.

## Project Structure

```text
src/main/java/com/demo/smartcampus/
├── auth/       Authentication controller, DTOs, security, and services
├── classroom/  Classroom entity, API, repository, DTOs, and service
├── common/     Exception handling and shared utilities
├── reservation/ Reservation and attendee entities, API, repositories, and services
└── user/       User entity, repository, DTOs, and services

src/main/resources/
├── application.yml
└── db/migration/   Flyway database migrations
```
testststst