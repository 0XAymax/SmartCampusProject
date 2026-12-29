# SmartCampus

> **Product vision and proposed design.** Sections 1–3 below describe the intended future product, including schema and behaviors that are not implemented. The current code, Flyway migrations, and tests are the source of truth. See [project-context/PROJECT.md](../project-context/PROJECT.md), [ARCHITECTURE.md](../project-context/ARCHITECTURE.md), and [API_CONTRACTS.md](../project-context/API_CONTRACTS.md) for the implemented state.
>
> Current differences include: fixed code-based booking limits; administrator-only classroom management reads; no seeded timetable, check-in, or configurable policies; no `audit_log` table; and no database guarantee of exactly one superadmin. Problem reports are implemented without photos. The proposed schemas below include additional columns and constraints not present in the migrations. Features and delete behavior associated with absent tables are proposals.

---

## 1. Product vision in one paragraph

SmartCampus helps students, teachers and club managers find a free room and request it. Every request is approved
or rejected by an administrator, and the organizer can invite people, who accept or decline. The app knows the
school timetable, so reservations go around courses and exams. It makes sure reserved rooms are actually used
(check-in, automatic release of no-shows), lets people report problems in rooms, and gives the administration real
usage data.

**Storyline:** Accounts → Find → Request → Approve → Check in → Report a problem → Measure.

---

## 2. Proposed roles, rooms, reservations and rules

### 2.1 Roles and who creates whom

```
Project config (.env: SUPERADMIN_NAME, SUPERADMIN_EMAIL, SUPERADMIN_PASSWORD)
   │  read at the first start, copied into the database
   ▼
Superadmin  (exactly one)  ── creates, enables, disables ──────►  Administrators
                                                                     │
                                         creates accounts with a predefined role and info,
                                         enables / disables them
                                                                     ▼
                                                      Teachers and Students
                                                      (students may manage clubs)
```

| Role | Who | Created by |
|---|---|---|
| Superadmin | the person who installs and runs SmartCampus | the project config, at first start |
| Administrator | school administration staff | the superadmin |
| Teacher | teachers and non-admin staff | an administrator |
| Student | students | an administrator |

- Every new account gets a **temporary password**; the user must change it at first login before doing anything else.
- **Club manager** is a responsibility, not a role: a flag on a Student account assigned to at least one active club.
- Any user can **log in, log out and delete their own account**.

### 2.2 School structure

Groups CP1, CP2 (prépa) and years 1–3 of GI, MGSI, IID (Mathématiques & Informatique), IRIC, Électrique,
Procédés. Each student has one group and each teacher one department; the **admin enters them when creating the
account** (`users.group_name`, `users.department`).

### 2.3 Semester calendar

08–12 and 14–18 course blocks; 12–14 lunch and 18–20 extra hours are free for study and clubs. The
timetable and exams are seeded for the first semester.

### 2.4 Rooms and room types

Room types are fixed in the code (`ClassroomType`):

| Type | Typical use |
|---|---|
| REGULAR | classes, studying, club meetings |
| LAB | practical courses, studying |
| SPORT | sport courses, sports clubs, tournaments |
| AMPHI | courses, exams, conferences, events |
| THEATRE | events, rehearsals, conferences |

Adding a type is a small code change (enum + database check), not an admin screen.

### 2.5 Booking rules

**Optional (the admin chooses whether to apply them):** limits on reservation time and on users, per role
(Student, club manager, Teacher):
- the maximum length of one reservation and a weekly quota of hours;
- which room types each kind of user can request.

With none set, any user can request any room for any length.

**Always applied:**

- **Every request needs an admin's approval.** A request starts as *pending*; **pending and approved reservations hold
  the room**; rejecting or cancelling releases it.
- A request is refused if the room is already held at that time, if the organizer already has an overlapping
  reservation, or if the people invited don't fit the room's **capacity**.
- The **organizer counts as attending**. When invitees accept, only their schedule conflicts are checked: limits
  apply to the organizer, never to the people invited.
- If a weekly quota is set, it uses **Africa/Casablanca** time and the week (Monday–Sunday) that contains the
  session's start; only sessions the user organizes count, not invitations.
- Times are in whole minutes, in the future, end after start.

Reservation types (COURSE, EXAM, STUDY, CLUB_MEETING, EVENT): courses and exams are seeded by the
school; the others say *why* a room is used (column `reservation_type`).

### 2.6 What each role can do

**Every user (Student, Teacher):** log in and out · change my password (forced at first login) · delete my account ·
see my timetable · search rooms and see their availability · request a room · invite people ·
accept or decline invitations · see my reservations and invitations · cancel my own reservation before it starts ·
check in · report a problem · receive notifications · turn e-mails off.

**Club manager (flag):** club meetings and events for the club.

**Administrator:** create Student and Teacher accounts with their role and info · enable / disable them ·
manage rooms and put them out of service · approve or reject requests · apply and set booking rules · cancel or move any reservation · manage
clubs · handle problem reports · see statistics.

**Superadmin:** everything an administrator can do · create administrators · enable / disable administrators.

### 2.7 How permissions are decided

| # | Check | Question | Example refused |
|---|---|---|---|
| 1 | Role | Does my role allow this action? | an admin creates an admin |
| 2 | Ownership | Is it mine (my reservation, my invitation, my report, my club)? Admins act on accounts below them. | a student cancels someone else's reservation |
| 3 | Limits | Is the room big enough and free, am I free, and (if the admin applies booking rules) am I within them? | 10 invited people in a 6-seat room |

---

## 3. Proposed database design

### 3.1 Proposed overview


| Group | Tables |
|---|---|
| Identity | `users` |
| Rooms | `classrooms`, `room_outage` |
| Booking | `reservations`, `reservation_attendees` |
| Organization & Support | `club`, `notification`, `problem_report` |
| System | `audit_log` |

### 3.2 Accounts: who creates whom

```
.env  (SUPERADMIN_NAME, SUPERADMIN_EMAIL, SUPERADMIN_PASSWORD)
  │  at the first start, SuperadminBootstrap copies it into users   (created_by = NULL)
  ▼
SUPERADMIN      exactly one (database rule)
  │  creates, enables, disables
  ▼
ADMINISTRATOR   created_by = the superadmin
  │  creates accounts with a role and info, enables, disables
  ▼
TEACHER / STUDENT   created_by = that admin      (student may manage clubs)
```

- The superadmin is in **both** places on purpose: `.env` is the seed, read only to create the account if it doesn't
  exist; the database row is the real account used to log in.
- Every created account gets a temporary password and `must_change_password = TRUE`.
- Admin **enables / disables** an account = `users.enabled` (`PATCH /api/users/{id}/status`).
- A user can **delete their own account**. What happens to their data:

| Data | On delete |
|---|---|
| their reservations (as organizer), invitations and notifications | deleted with the account |
| problem reports, room outages they created | kept, person set to empty |
| a club they managed | kept, without a manager until an admin picks one |
| audit log rows, accounts/rooms they created, reservations they reviewed | kept, person set to empty |


### 3.3 Proposed tables and columns

#### users

| Column | Type |
|---|---|
| id | UUID PK |
| email | VARCHAR(255) NN UQ |
| full_name | VARCHAR(100) NN |
| password_hash | VARCHAR(255) NN |
| role | VARCHAR(20) NN: STUDENT, TEACHER, ADMINISTRATOR, SUPERADMIN |
| group_name | VARCHAR(20) |
| department | VARCHAR(100) |
| enabled | BOOLEAN NN, default true |
| club_manager | BOOLEAN NN, default false |
| must_change_password | BOOLEAN NN |
| email_notifications_enabled | BOOLEAN NN, default true |
| created_by | UUID FK → users |
| created_at, updated_at | TSTZ NN |

#### classrooms

| Column | Type |
|---|---|
| id | UUID PK |
| name | VARCHAR(100) NN UQ |
| department | VARCHAR(100) NN |
| building | VARCHAR(50) |
| floor | INTEGER |
| type | VARCHAR(20) NN: SPORT, LAB, REGULAR, AMPHI, THEATRE |
| capacity | INTEGER NN, > 0 |
| equipment | JSONB NN, default [] |
| description | VARCHAR(1000) |
| created_by | UUID FK → users |
| created_at, updated_at | TSTZ NN |

#### room_outage

| Column | Type |
|---|---|
| id | UUID PK |
| classroom_id | UUID FK → classrooms NN |
| time_range | TSTZRANGE NN |
| reason | VARCHAR(500) NN |
| created_by | UUID FK → users |
| created_at | TSTZ NN |

#### reservations

| Column | Type |
|---|---|
| id | UUID PK |
| classroom_id | UUID FK → classrooms NN |
| organizer_id | UUID FK → users NN |
| reservation_type | VARCHAR(20) NN: COURSE, EXAM, STUDY, CLUB_MEETING, EVENT |
| origin | VARCHAR(10) NN: USER, SEEDED |
| club_id | UUID FK → club |
| group_name | VARCHAR(20) |
| series_id | UUID |
| title | VARCHAR(150) NN |
| reason | VARCHAR(1000) |
| start_time, end_time | TSTZ NN, end > start |
| status | VARCHAR(25) NN: PENDING_APPROVAL, APPROVED, REJECTED, CANCELLED, NO_SHOW |
| checked_in_at | TSTZ |
| reviewed_by | UUID FK → users |
| reviewed_at | TSTZ |
| review_comment | VARCHAR(1000) |
| created_at, updated_at | TSTZ NN |

#### reservation_attendees

| Column | Type |
|---|---|
| id | UUID PK |
| reservation_id | UUID FK → reservations NN |
| user_id | UUID FK → users NN |
| status | VARCHAR(20) NN: PENDING, ACCEPTED, DECLINED |
| responded_at | TSTZ |
| created_at | TSTZ NN |

Unique: (reservation_id, user_id)

#### club

| Column | Type |
|---|---|
| id | UUID PK |
| name | VARCHAR(100) NN UQ |
| manager_id | UUID FK → users |
| is_active | BOOLEAN NN, default true |
| created_at, updated_at | TSTZ NN |

#### notification

| Column | Type |
|---|---|
| id | UUID PK |
| recipient_id | UUID FK → users NN |
| title | VARCHAR(150) NN |
| body | VARCHAR(1000) NN |
| source_entity_type | VARCHAR(30) |
| source_entity_id | UUID |
| is_read | BOOLEAN NN, default false |
| created_at | TSTZ NN |

#### problem_report

| Column | Type |
|---|---|
| id | UUID PK |
| classroom_id | UUID FK → classrooms NN |
| reporter_id | UUID FK → users |
| category | VARCHAR(20) NN: EQUIPMENT, CLEANLINESS, NETWORK, OTHER |
| description | TEXT NN |
| status | VARCHAR(20) NN: OPEN, IN_PROGRESS, RESOLVED |
| created_at, updated_at | TSTZ NN |

#### audit_log

| Column | Type |
|---|---|
| id | UUID PK |
| actor_id | UUID FK → users |
| entity_type | VARCHAR(30) NN |
| entity_id | UUID NN |
| action | VARCHAR(40) NN |
| old_value | JSONB |
| new_value | JSONB |
| detail | VARCHAR(500) |
| created_at | TSTZ NN |

### 3.4 Proposed links (15 foreign keys)

| From | To | On delete |
|---|---|---|
| `users.created_by` | users | set NULL |
| `classrooms.created_by` | users | set NULL |
| `room_outage.classroom_id` | classrooms | cascade |
| `room_outage.created_by` | users | set NULL |
| `club.manager_id` | users | set NULL |
| `notification.recipient_id` | users | cascade |
| `problem_report.classroom_id` | classrooms | cascade |
| `problem_report.reporter_id` | users | set NULL |
| `reservations.classroom_id` | classrooms | refused while reservations exist |
| `reservations.organizer_id` | users | cascade |
| `reservations.club_id` | club | set NULL |
| `reservations.reviewed_by` | users | set NULL |
| `reservation_attendees.reservation_id` | reservations | cascade |
| `reservation_attendees.user_id` | users | cascade |
| `audit_log.actor_id` | users | set NULL |
