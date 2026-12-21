# AHSS School Management System - Change Log

Base: your latest local project (RAR upload). Same architecture: Java 21, Maven WAR,
Tomcat 10.1, Servlets + DAO, JDBC, Gson, HTML/CSS/JavaScript. No new dependency.

## Database changes
**None applied.** No table, column or relationship was added or changed.
One optional change is proposed and NOT applied: `Database/migrations/001_student_status_PROPOSED.sql`.

## Modified files
| File | Change |
|---|---|
| `Backend/LoginServlet.java` | role profile + active-teacher check, new session id on login (no session fixation), "server" error when the database is down |
| `Backend/UserDAO.java` | login email compared case-insensitively |
| `Backend/Student.java` | `classId`, `email`, new constructors (old ones kept) |
| `Backend/StudentDAO.java` | list reads `class_id`, `class_name`, `email` (join `classes`, `users`); added `updateStudent`, `removeStudent`; registration logic unchanged |
| `Backend/AdminStudentServlet.java` | now extends `ApiServlet`; same URL and actions, plus `updateStudent`, `removeStudent`, validation |
| `Backend/TimetableDao.java` | added `listDetailed`, `isAssigned`, `findOverlap` (original methods unchanged) |
| `Backend/StudentAttendanceDao.java` | added `sheet`, `saveAll` (insert-or-update) |
| `Backend/TeacherAttendanceDao.java` | added `listForDate`, `saveAll` (insert-or-update) |
| `webapp/Admin.html` | new sections (Assign Teachers, Timetable, Student Fees), edit dialog, extra dashboard cards, logout link works under any context path |
| `webapp/Teacher.html`, `webapp/Student.html` | rebuilt in the same template/design, wired to the database; student profile is read-only |
| `webapp/Login.html` | removed the `file://` demo login |
| `webapp/js/admin.js` | rewritten: no localStorage/demo data, every module uses the servlets |

## Created files
`Backend/`: `DbUtil`, `Api`, `ApiServlet`, `AuthFilter`, `AccessDao`, `FeeDao`, `ExamDao`, `ReportDao`, `StatsDao`,
`AdminTeacherServlet`, `AdminClassServlet`, `AdminTimetableServlet`, `AdminAttendanceServlet`, `AdminFeeServlet`,
`AdminStatsServlet`, `TeacherApiServlet`, `StudentApiServlet`.
`webapp/js/`: `common.js`, `teacher.js`, `student.js`.
`docs/DEPLOY_AND_TEST.md`, `docs/PBKDF2_PLAN.md`, `Database/migrations/001_student_status_PROPOSED.sql`, this file.

## Removed files
`webapp/js/prototype.js` - the localStorage demo script that powered the old Teacher/Student pages (no longer referenced).

## Completed features
* Login for Admin / Teacher / Student with sessions, role filter on pages and APIs, logout.
* Admin: students (add, edit, remove), teachers (add, edit, remove), classes (add, edit, delete),
  teacher assignments (teacher + class + subject), timetable (create, view, update, delete, overlap checks),
  teacher attendance (insert-or-update), student fees (single, whole class, paid/unpaid, delete unpaid, totals),
  dashboard statistics.
* Teacher: assigned classes (assignments + class teacher), student attendance (P/A/L), own timetable,
  exams (create, edit, delete) and results (grades calculated), weekly/monthly/all-time reports.
* Student: read-only profile, class + subjects + teachers, attendance, own-class timetable, results, report.
* All three dashboards read the same `timetable` rows.

## Remaining / pending (needs your decision)
1. Student ACTIVE/LEFT status - SQL proposed, not applied. Until then a student with attendance/results/fees cannot be removed (clear message).
2. PBKDF2 hashing - plan in `docs/PBKDF2_PLAN.md`, not implemented. Passwords are still plain text.
3. `Main.java` / `AdminDashboard.java` (console test code, hard-coded test login) are untouched.
4. Student fee view for students was not in the requested scope.
5. Needs your local test: I could not run Maven or Oracle here (see summary).
