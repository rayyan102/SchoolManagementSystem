# Build, deploy and test

## Build
Requirements: Java 21, Maven, Tomcat 10.1, Oracle XE with the AHSS schema (`Database/AHSS.SQL`).

1. Set the database password where Tomcat can see it (same as before):
   `AHSS_DB_PASSWORD` environment variable. Restart Tomcat/VS Code after setting it.
2. In the project folder: `mvn clean package`
3. Delete the old `webapps/school-management-system` folder and old WAR in Tomcat,
   copy `target/school-management-system.war` into `webapps`, start Tomcat.
4. Open `http://localhost:8080/school-management-system/Login.html`
   and press **Ctrl+F5** the first time (the page scripts are versioned, but old copies may be cached).
5. Browser console (F12) should show `admin.js build 2026-12-21` (or teacher.js / student.js).

## Test data you need
Log in as an admin and create, in this order:
1. Teachers (Admin > Add Teacher)  2. Classes (Admin > Manage Classes)
3. Subjects + assignments (Admin > Assign Teachers)  4. Students (Admin > Add Student)
5. Timetable entries  6. Fees.

## Checklist - Login and security (all roles)
- [ ] Wrong password shows "Wrong email or password".
- [ ] Opening `Admin.html`, `Teacher.html`, `Student.html` (any letter case) while logged out goes to the login page.
- [ ] A teacher/student typing `/Admin.html` or `/admin/students` is refused (login page / 403).
- [ ] An email created with capital letters (Bilal@Test.com) can log in with any letter case.
- [ ] A removed teacher gets "This account is not active".
- [ ] Logout returns to login; the Back button does not show the dashboard again.

## Checklist - Admin
- [ ] Dashboard numbers match the database (students, teachers, classes, present today, fees, slots).
- [ ] Add / edit / remove student; Class column, class filter and email are filled.
- [ ] Removing a student with attendance, results or fees is refused with a clear message.
- [ ] Add / edit / remove teacher (phone like 0300-1234567 works; teacher disappears from Remove list).
- [ ] Create / rename / delete class (delete refused while it has students etc.).
- [ ] Assign teacher + class + subject; the same class+subject twice is refused; change teacher; remove.
- [ ] Timetable: class -> teacher -> subject; add, edit, delete; overlapping class or teacher time is refused; end before start is refused.
- [ ] Teacher attendance: save, reload the same date (values remain), change and save again (no duplicate error).
- [ ] Fees: add one fee, add for a whole class, duplicate month refused, mark paid / unpaid, delete unpaid, filters, totals.

## Checklist - Teacher
- [ ] Only the teacher's own classes appear (assignments + class where they are class teacher).
- [ ] Student attendance P/A/L: save, reload, change, save again.
- [ ] Timetable shows only this teacher's periods (same rows the admin created).
- [ ] Create exam only for a class + subject assigned to the teacher; edit; delete (removes its results).
- [ ] Enter results: marks above total are refused; grade is calculated; empty mark removes the result.
- [ ] Reports: week / month / all-time per class; View shows the student's attendance and results.

## Checklist - Student
- [ ] Profile menu shows name, ID, class, gender, date of birth, admission date, email (read-only).
- [ ] Dashboard counts and attendance table match what teachers marked.
- [ ] My Class shows the class teacher and subjects with teachers.
- [ ] Timetable shows only the student's own class (same rows as the admin created).
- [ ] Results and Report match what the teacher entered.
- [ ] Opening `/student/api?action=me` as a teacher or admin is refused.
