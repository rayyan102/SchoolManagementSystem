# Password hashing (PBKDF2) - implementation plan (NOT implemented yet)

You approved PBKDF2 with a backward-compatible migration, on the condition that
the plan is shown first. Nothing in this plan has been applied.

## What I inspected
* `users.pass` is `VARCHAR2(255)` - enough room for a hashed value (about 100 characters).
* `UserDAO.login` compares the typed password with the stored value in SQL:
  `WHERE LOWER(email) = LOWER(?) AND pass = ?` (plain text).
* `registerStudent`, `registerTeacher`, `registerAdmin` insert the password as given.
* Passwords are only handled in: `LoginServlet`, `UserDAO`, the three register
  methods, and the servlets that call them (`AdminStudentServlet`, `AdminTeacherServlet`).

## Plan (no schema change, no new library - uses `javax.crypto` from the JDK)
1. New class `PasswordUtil`: PBKDF2WithHmacSHA256, 210 000 iterations, 16-byte random salt,
   32-byte key, stored as `pbkdf2$210000$<salt-base64>$<hash-base64>`.
   `verify()` uses a constant-time comparison.
2. `UserDAO.login`: look the user up by email only, then
   * if `pass` starts with `pbkdf2$` -> verify the hash;
   * otherwise (old plain-text row) -> compare plain text, and when it matches,
     re-hash the password and update that row. Every user is therefore migrated
     automatically the first time they log in; nobody is locked out.
3. The two admin servlets hash the password before calling the unchanged
   `registerStudent` / `registerTeacher` DAO methods. (`registerAdmin` is used only from the console.)
4. A small optional admin-side "reset password" action can be added if you want one.

## Risks
* A bug in step 2 could lock users out -> mitigation: back up the table first
  (`CREATE TABLE users_backup AS SELECT * FROM users;`) and test with one account.
* Hashing cannot be reversed, so after migration a rollback means restoring from the backup.

## Files that would change
`PasswordUtil.java` (new), `UserDAO.java`, `AdminStudentServlet.java`, `AdminTeacherServlet.java`.
Database impact: none (data only changes when users log in).
