package Backend;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/** Admin: students (list, add, edit, remove) and the class list for dropdowns. */
@WebServlet("/admin/students")
public class AdminStudentServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    private final StudentDAO studentDAO = new StudentDAO();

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
            case "getStudents":
                List<Student> students = studentDAO.getAllStudents();
                return students;
            case "addStudent":
                ctx.requirePost();
                return addStudent(ctx);
            case "updateStudent":
                ctx.requirePost();
                return updateStudent(ctx);
            case "removeStudent":
                ctx.requirePost();
                return removeStudent(ctx);
            default:
                throw Api.bad("Invalid action.");
        }
    }

    private String gender(String value) {
        if ("M".equalsIgnoreCase(value) || "Male".equalsIgnoreCase(value)) {
            return "M";
        }
        if ("F".equalsIgnoreCase(value) || "Female".equalsIgnoreCase(value)) {
            return "F";
        }
        throw Api.bad("Invalid gender.");
    }

    private String dob(String value) {
        try {
            LocalDate d = LocalDate.parse(value);
            if (d.isAfter(LocalDate.now())) {
                throw Api.bad("Date of birth cannot be in the future.");
            }
            return d.toString();
        } catch (DateTimeParseException e) {
            throw Api.bad("Date of birth is not valid.");
        }
    }

    private void requireClass(int classId) throws Exception {
        if (DbUtil.count("SELECT COUNT(*) FROM classes WHERE class_id = ?", classId) == 0) {
            throw Api.bad("Selected class does not exist.");
        }
    }

    private Object addStudent(Ctx ctx) throws Exception {
        String fullName = Api.name(Api.str(ctx.req, "fullName"), "Full name", 100);
        String gender = gender(Api.required(ctx.req, "gender", "Gender"));
        String dob = dob(Api.required(ctx.req, "dob", "Date of birth"));
        int classId = Api.intParam(ctx.req, "classId", "Class");
        String email = Api.email(Api.str(ctx.req, "email"));
        String password = Api.password(ctx.req.getParameter("password"));

        requireClass(classId);
        if (DbUtil.count("SELECT COUNT(*) FROM users WHERE LOWER(email) = ?", email) > 0) {
            throw Api.bad("This email is already used by another account.");
        }

        // registerStudent expects "Male" / "Female" (unchanged DAO)
        boolean done = studentDAO.registerStudent(fullName,
                "M".equals(gender) ? "Male" : "Female", dob, classId, email, password);
        if (!done) {
            throw Api.bad("Student registration failed.");
        }
        return Api.ok("Student registered successfully");
    }

    private Object updateStudent(Ctx ctx) throws Exception {
        int studentId = Api.intParam(ctx.req, "studentId", "Student");
        String fullName = Api.name(Api.str(ctx.req, "fullName"), "Full name", 100);
        String gender = gender(Api.required(ctx.req, "gender", "Gender"));
        String dob = dob(Api.required(ctx.req, "dob", "Date of birth"));
        int classId = Api.intParam(ctx.req, "classId", "Class");
        requireClass(classId);

        if (!studentDAO.updateStudent(studentId, fullName, gender, dob, classId)) {
            throw Api.bad("Student not found.");
        }
        return Api.ok("Student updated successfully.");
    }

    private Object removeStudent(Ctx ctx) throws Exception {
        int studentId = Api.intParam(ctx.req, "studentId", "Student");
        String problem = studentDAO.removeStudent(studentId);
        if (problem != null) {
            throw Api.bad(problem);
        }
        return Api.ok("Student removed successfully.");
    }
}
