package Backend;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/** Admin: teacher attendance (table teacher_attendance). */
@WebServlet("/admin/attendance")
public class AdminAttendanceServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    private final TeacherAttendanceDao dao = new TeacherAttendanceDao();

    @Override
    protected String role() {
        return "ADMIN";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        switch (action) {
            case "getAttendance":
                return dao.listForDate(Api.dateParam(ctx.req, "date", "Date"));
            case "saveAttendance":
                ctx.requirePost();
                return save(ctx);
            default:
                throw Api.bad("Invalid action.");
        }
    }

    private Object save(Ctx ctx) throws Exception {
        LocalDate date = Api.dateParam(ctx.req, "date", "Date");
        if (date.isAfter(LocalDate.now())) {
            throw Api.bad("Attendance cannot be marked for a future date.");
        }
        List<Map<String, Object>> entries = Api.jsonList(ctx.req, "entries");
        if (entries.isEmpty()) {
            throw Api.bad("There is no teacher to save.");
        }

        List<Integer> ids = new ArrayList<>();
        List<String> statuses = new ArrayList<>();
        for (Map<String, Object> e : entries) {
            int teacherId = Api.num(e, "teacherId");
            if (DbUtil.count("SELECT COUNT(*) FROM teacher WHERE teacher_id = ? "
                    + "AND status = 'ACTIVE'", teacherId) == 0) {
                throw Api.bad("Teacher " + teacherId + " is not an active teacher.");
            }
            ids.add(teacherId);
            statuses.add(Api.status(Api.text(e, "status")));
        }

        int saved = dao.saveAll(date, ids, statuses, ctx.profileId());
        return Api.ok("Attendance saved for " + saved + " teacher(s) on " + date + ".");
    }
}
