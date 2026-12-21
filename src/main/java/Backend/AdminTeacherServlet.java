package Backend;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.servlet.annotation.WebServlet;

/** Admin: teachers (list, add, edit, remove). */
@WebServlet("/admin/teachers")
public class AdminTeacherServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    private final TeacherDao teacherDao = new TeacherDao();

    @Override
    protected String role() {
        return "ADMIN";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        switch (action) {
            case "getTeachers":
                return getTeachers();
            case "addTeacher":
                ctx.requirePost();
                return addTeacher(ctx);
            case "updateTeacher":
                ctx.requirePost();
                return updateTeacher(ctx);
            case "removeTeacher":
                ctx.requirePost();
                return removeTeacher(ctx);
            default:
                throw Api.bad("Invalid action.");
        }
    }

    private Object getTeachers() throws Exception {
        List<Map<String, Object>> teachers = DbUtil.query(
                "SELECT t.teacher_id, t.full_name, t.phone, t.status, u.email "
              + "FROM teacher t JOIN users u ON u.user_id = t.user_id "
              + "ORDER BY t.teacher_id");

        // classes of each teacher: assignments + class teacher
        Map<Object, Set<String>> classNames = new HashMap<>();
        for (Map<String, Object> r : DbUtil.query(
                "SELECT ta.teacher_id, c.class_name FROM teacher_assignment ta "
              + "JOIN classes c ON c.class_id = ta.class_id")) {
            classNames.computeIfAbsent(r.get("teacherId"), k -> new LinkedHashSet<>())
                      .add((String) r.get("className"));
        }
        for (Map<String, Object> r : DbUtil.query(
                "SELECT teacher_id, class_name FROM classes WHERE teacher_id IS NOT NULL")) {
            classNames.computeIfAbsent(r.get("teacherId"), k -> new LinkedHashSet<>())
                      .add((String) r.get("className"));
        }

        for (Map<String, Object> t : teachers) {
            t.put("phone", Api.phoneText(t.get("phone")));
            Set<String> names = classNames.get(t.get("teacherId"));
            t.put("classes", names == null ? new ArrayList<String>()
                                           : new ArrayList<>(names));
        }
        return teachers;
    }

    private Object addTeacher(Ctx ctx) throws Exception {
        String fullName = Api.name(Api.str(ctx.req, "fullName"), "Full name", 100);
        String phone = Api.phoneDigits(Api.str(ctx.req, "phone"));
        String email = Api.email(Api.str(ctx.req, "email"));
        String password = Api.password(ctx.req.getParameter("password"));

        if (DbUtil.count("SELECT COUNT(*) FROM users WHERE LOWER(email) = ?", email) > 0) {
            throw Api.bad("This email is already used by another account.");
        }
        if (!teacherDao.registerTeacher(fullName, phone, email, password)) {
            throw Api.bad("Teacher registration failed.");
        }
        return Api.ok("Teacher created successfully.");
    }

    private Object updateTeacher(Ctx ctx) throws Exception {
        int teacherId = Api.intParam(ctx.req, "teacherId", "Teacher");
        String fullName = Api.name(Api.str(ctx.req, "fullName"), "Full name", 100);
        String phone = Api.phoneDigits(Api.str(ctx.req, "phone"));

        int rows = DbUtil.update(
                "UPDATE teacher SET full_name = ?, phone = ? WHERE teacher_id = ?",
                fullName, new java.math.BigDecimal(phone), teacherId);
        if (rows == 0) {
            throw Api.bad("Teacher not found.");
        }
        return Api.ok("Teacher updated successfully.");
    }

    /**
     * The teacher is marked LEFT (so the login is blocked), is removed as class
     * teacher, and loses the class/subject assignments and timetable slots,
     * so another teacher can take them. Attendance and exam records stay.
     */
    private Object removeTeacher(Ctx ctx) throws Exception {
        int teacherId = Api.intParam(ctx.req, "teacherId", "Teacher");

        int slots = DbUtil.tx(con -> {
            if (DbUtil.update(con,
                    "UPDATE teacher SET status = 'LEFT' WHERE teacher_id = ? "
                  + "AND status = 'ACTIVE'", teacherId) == 0) {
                throw Api.bad("Teacher not found or already removed.");
            }
            DbUtil.update(con,
                    "UPDATE classes SET teacher_id = NULL WHERE teacher_id = ?", teacherId);
            int removedSlots = DbUtil.update(con,
                    "DELETE FROM timetable WHERE teacher_id = ?", teacherId);
            DbUtil.update(con,
                    "DELETE FROM teacher_assignment WHERE teacher_id = ?", teacherId);
            return removedSlots;
        });
        return Api.ok("Teacher removed. " + slots + " timetable slot(s) were cleared.");
    }
}
