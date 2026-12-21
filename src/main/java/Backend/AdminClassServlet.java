package Backend;

import java.util.List;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/**
 * Admin: classes, class teachers and teacher assignments
 * (teacher + class + subject, table teacher_assignment).
 */
@WebServlet("/admin/classes")
public class AdminClassServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    private final ClassesDao classesDao = new ClassesDao();
    private final SubjectDAO subjectDao = new SubjectDAO();
    private final TeacherAssignmentDao assignmentDao = new TeacherAssignmentDao();

    @Override
    protected String role() {
        return "ADMIN";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        switch (action) {
            case "getClasses":
                return DbUtil.query(
                    "SELECT c.class_id, c.class_name, c.teacher_id AS class_teacher_id, "
                  + "t.full_name AS class_teacher_name, "
                  + "(SELECT COUNT(*) FROM student s WHERE s.class_id = c.class_id) "
                  + "AS student_count "
                  + "FROM classes c LEFT JOIN teacher t ON t.teacher_id = c.teacher_id "
                  + "ORDER BY c.class_id");
            case "getSubjects":
                return DbUtil.query(
                    "SELECT subject_id, subject_name FROM subject ORDER BY subject_name");
            case "getAssignments":
                return DbUtil.query(
                    "SELECT ta.assignment_id, ta.teacher_id, t.full_name AS teacher_name, "
                  + "t.status AS teacher_status, ta.class_id, c.class_name, "
                  + "ta.subject_id, s.subject_name "
                  + "FROM teacher_assignment ta "
                  + "JOIN teacher t ON t.teacher_id = ta.teacher_id "
                  + "JOIN classes c ON c.class_id = ta.class_id "
                  + "JOIN subject s ON s.subject_id = ta.subject_id "
                  + "ORDER BY c.class_name, s.subject_name");
            case "addClass":
                ctx.requirePost();
                return addClass(ctx);
            case "updateClass":
                ctx.requirePost();
                return updateClass(ctx);
            case "deleteClass":
                ctx.requirePost();
                return deleteClass(ctx);
            case "addSubject":
                ctx.requirePost();
                return addSubject(ctx);
            case "addAssignment":
                ctx.requirePost();
                return addAssignment(ctx);
            case "updateAssignment":
                ctx.requirePost();
                return updateAssignment(ctx);
            case "removeAssignment":
                ctx.requirePost();
                return removeAssignment(ctx);
            default:
                throw Api.bad("Invalid action.");
        }
    }

    // ---------- classes ----------
    private void requireActiveTeacher(int teacherId) throws Exception {
        if (DbUtil.count("SELECT COUNT(*) FROM teacher WHERE teacher_id = ? "
                + "AND status = 'ACTIVE'", teacherId) == 0) {
            throw Api.bad("Selected teacher does not exist or is not active.");
        }
    }

    private Object addClass(Ctx ctx) throws Exception {
        String name = Api.name(Api.str(ctx.req, "className"), "Class name", 50);
        int teacherId = Api.optInt(ctx.req, "teacherId");

        if (DbUtil.count("SELECT COUNT(*) FROM classes WHERE LOWER(class_name) = ?",
                name.toLowerCase()) > 0) {
            throw Api.bad("This class already exists.");
        }
        if (teacherId > 0) {
            requireActiveTeacher(teacherId);
        }
        if (!classesDao.addClass(name, teacherId)) {
            throw Api.bad("Class could not be created.");
        }
        return Api.ok("Class \"" + name + "\" created.");
    }

    private Object updateClass(Ctx ctx) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        String name = Api.name(Api.str(ctx.req, "className"), "Class name", 50);
        int teacherId = Api.optInt(ctx.req, "teacherId");

        if (DbUtil.count("SELECT COUNT(*) FROM classes WHERE LOWER(class_name) = ? "
                + "AND class_id <> ?", name.toLowerCase(), classId) > 0) {
            throw Api.bad("Another class already has this name.");
        }
        if (teacherId > 0) {
            requireActiveTeacher(teacherId);
        }
        int rows = teacherId > 0
                ? DbUtil.update("UPDATE classes SET class_name = ?, teacher_id = ? "
                        + "WHERE class_id = ?", name, teacherId, classId)
                : DbUtil.update("UPDATE classes SET class_name = ?, teacher_id = NULL "
                        + "WHERE class_id = ?", name, classId);
        if (rows == 0) {
            throw Api.bad("Class not found.");
        }
        return Api.ok("Class updated.");
    }

    private Object deleteClass(Ctx ctx) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        Map<String, Object> use = DbUtil.one(
                "SELECT (SELECT COUNT(*) FROM student WHERE class_id = ?) AS students, "
              + "(SELECT COUNT(*) FROM teacher_assignment WHERE class_id = ?) AS assignments, "
              + "(SELECT COUNT(*) FROM timetable WHERE class_id = ?) AS slots, "
              + "(SELECT COUNT(*) FROM exam WHERE class_id = ?) AS exams, "
              + "(SELECT COUNT(*) FROM student_attendance WHERE class_id = ?) AS attendance "
              + "FROM dual", classId, classId, classId, classId, classId);
        if (use == null) {
            throw Api.bad("Class not found.");
        }
        StringBuilder why = new StringBuilder();
        append(why, use, "students", "student(s)");
        append(why, use, "assignments", "teacher assignment(s)");
        append(why, use, "slots", "timetable slot(s)");
        append(why, use, "exams", "exam(s)");
        append(why, use, "attendance", "attendance record(s)");
        if (why.length() > 0) {
            throw Api.bad("This class cannot be deleted because it still has "
                    + why + ".");
        }
        if (DbUtil.update("DELETE FROM classes WHERE class_id = ?", classId) == 0) {
            throw Api.bad("Class not found.");
        }
        return Api.ok("Class deleted.");
    }

    private void append(StringBuilder sb, Map<String, Object> m, String key, String label) {
        long n = ((Number) m.get(key)).longValue();
        if (n > 0) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(n).append(' ').append(label);
        }
    }

    // ---------- subjects (only what the assignment screen needs) ----------
    private Object addSubject(Ctx ctx) throws Exception {
        String name = Api.name(Api.str(ctx.req, "subjectName"), "Subject name", 80);
        if (DbUtil.count("SELECT COUNT(*) FROM subject WHERE LOWER(subject_name) = ?",
                name.toLowerCase()) > 0) {
            throw Api.bad("This subject already exists.");
        }
        if (!subjectDao.addSubject(name)) {
            throw Api.bad("Subject could not be added.");
        }
        return Api.ok("Subject \"" + name + "\" added.");
    }

    // ---------- assignments ----------
    private Object addAssignment(Ctx ctx) throws Exception {
        int teacherId = Api.intParam(ctx.req, "teacherId", "Teacher");
        int classId = Api.intParam(ctx.req, "classId", "Class");
        int subjectId = Api.intParam(ctx.req, "subjectId", "Subject");

        requireActiveTeacher(teacherId);
        if (DbUtil.count("SELECT COUNT(*) FROM classes WHERE class_id = ?", classId) == 0) {
            throw Api.bad("Selected class does not exist.");
        }
        if (DbUtil.count("SELECT COUNT(*) FROM subject WHERE subject_id = ?", subjectId) == 0) {
            throw Api.bad("Selected subject does not exist.");
        }
        Map<String, Object> existing = DbUtil.one(
                "SELECT t.full_name FROM teacher_assignment ta "
              + "JOIN teacher t ON t.teacher_id = ta.teacher_id "
              + "WHERE ta.class_id = ? AND ta.subject_id = ?", classId, subjectId);
        if (existing != null) {
            throw Api.bad("This subject is already assigned in this class to "
                    + existing.get("fullName") + ".");
        }
        if (!assignmentDao.assignTeacher(teacherId, classId, subjectId)) {
            throw Api.bad("Assignment could not be saved.");
        }
        return Api.ok("Teacher assigned.");
    }

    /** Gives an assignment to another teacher (timetable slots follow). */
    private Object updateAssignment(Ctx ctx) throws Exception {
        int assignmentId = Api.intParam(ctx.req, "assignmentId", "Assignment");
        int teacherId = Api.intParam(ctx.req, "teacherId", "Teacher");
        requireActiveTeacher(teacherId);

        DbUtil.tx(con -> {
            Map<String, Object> a = DbUtil.one(con,
                    "SELECT teacher_id, class_id, subject_id FROM teacher_assignment "
                  + "WHERE assignment_id = ?", assignmentId);
            if (a == null) {
                throw Api.bad("Assignment not found.");
            }
            DbUtil.update(con,
                    "UPDATE teacher_assignment SET teacher_id = ? WHERE assignment_id = ?",
                    teacherId, assignmentId);
            DbUtil.update(con,
                    "UPDATE timetable SET teacher_id = ? WHERE class_id = ? "
                  + "AND subject_id = ? AND teacher_id = ?",
                    teacherId, a.get("classId"), a.get("subjectId"), a.get("teacherId"));
            return null;
        });
        return Api.ok("Assignment updated.");
    }

    private Object removeAssignment(Ctx ctx) throws Exception {
        int assignmentId = Api.intParam(ctx.req, "assignmentId", "Assignment");

        int slots = DbUtil.tx(con -> {
            Map<String, Object> a = DbUtil.one(con,
                    "SELECT teacher_id, class_id, subject_id FROM teacher_assignment "
                  + "WHERE assignment_id = ?", assignmentId);
            if (a == null) {
                throw Api.bad("Assignment not found.");
            }
            int removed = DbUtil.update(con,
                    "DELETE FROM timetable WHERE class_id = ? AND subject_id = ? "
                  + "AND teacher_id = ?",
                    a.get("classId"), a.get("subjectId"), a.get("teacherId"));
            DbUtil.update(con,
                    "DELETE FROM teacher_assignment WHERE assignment_id = ?", assignmentId);
            return removed;
        });
        return Api.ok("Assignment removed. " + slots + " timetable slot(s) were cleared.");
    }
}
