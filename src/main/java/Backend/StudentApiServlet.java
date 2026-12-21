package Backend;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/**
 * Student dashboard API (read-only). The student and the class come from the
 * session and the database, never from request parameters, so a student can
 * only see their own records and their own class timetable.
 */
@WebServlet("/student/api")
public class StudentApiServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    private final ReportDao reportDao = new ReportDao();

    @Override
    protected String role() {
        return "STUDENT";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        int studentId = ctx.profileId();
        LocalDate from = ReportDao.periodStart(Api.str(ctx.req, "period"));

        switch (action) {
            case "me":
                return profile(studentId);
            case "classInfo":
                return classInfo(studentId);
            case "attendance":
                return attendance(studentId, from);
            case "timetable":
                Map<String, Object> mine = profile(studentId);
                return new TimetableDao().listDetailed(
                        ((Number) mine.get("classId")).intValue(), 0);
            case "results":
                return reportDao.resultsOfStudent(studentId, from);
            case "report":
                return report(studentId, from);
            default:
                throw Api.bad("Invalid action.");
        }
    }

    private Map<String, Object> profile(int studentId) throws Exception {
        Map<String, Object> me = DbUtil.one(
                "SELECT s.student_id AS id, s.full_name AS name, s.gender, "
              + "s.date_of_birth, s.admission_date, s.class_id, c.class_name, "
              + "u.email, ct.full_name AS class_teacher_name "
              + "FROM student s JOIN classes c ON c.class_id = s.class_id "
              + "JOIN users u ON u.user_id = s.user_id "
              + "LEFT JOIN teacher ct ON ct.teacher_id = c.teacher_id "
              + "WHERE s.student_id = ?", studentId);
        if (me == null) {
            throw new Api.ApiException(403, "Student profile not found.");
        }
        String g = String.valueOf(me.get("gender"));
        me.put("gender", "M".equals(g) ? "Male" : "F".equals(g) ? "Female" : "—");
        return me;
    }

    private Object classInfo(int studentId) throws Exception {
        Map<String, Object> me = profile(studentId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("classId", me.get("classId"));
        out.put("className", me.get("className"));
        out.put("classTeacherName", me.get("classTeacherName"));
        out.put("studentId", me.get("id"));
        out.put("subjects", DbUtil.query(
                "SELECT s.subject_name, t.full_name AS teacher_name "
              + "FROM teacher_assignment ta "
              + "JOIN subject s ON s.subject_id = ta.subject_id "
              + "JOIN teacher t ON t.teacher_id = ta.teacher_id "
              + "WHERE ta.class_id = ? ORDER BY s.subject_name",
                me.get("classId")));
        return out;
    }

    private Map<String, Object> totals(int studentId, LocalDate from) throws Exception {
        Map<String, Object> t = reportDao.attendanceTotals(studentId, from);
        long p = ((Number) t.get("presentDays")).longValue();
        long a = ((Number) t.get("absentDays")).longValue();
        long l = ((Number) t.get("leaveDays")).longValue();
        long all = p + a + l;
        t.put("totalDays", all);
        t.put("attendancePercent",
                all == 0 ? null : Math.round(p * 1000.0 / all) / 10.0);
        return t;
    }

    private Object attendance(int studentId, LocalDate from) throws Exception {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totals", totals(studentId, from));
        out.put("records", reportDao.attendanceList(studentId, from));
        return out;
    }

    private Object report(int studentId, LocalDate from) throws Exception {
        List<Map<String, Object>> results = reportDao.resultsOfStudent(studentId, from);

        double sum = 0;
        for (Map<String, Object> r : results) {
            sum += ((Number) r.get("percent")).doubleValue();
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("student", profile(studentId));
        out.put("attendance", totals(studentId, from));
        out.put("results", results);
        out.put("averagePercent", results.isEmpty() ? null
                : Math.round(sum * 10.0 / results.size()) / 10.0);
        return out;
    }
}
