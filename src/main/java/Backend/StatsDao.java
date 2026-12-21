package Backend;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Numbers for the Admin dashboard. */
public class StatsDao {

    public Map<String, Object> dashboard() throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("students", DbUtil.count("SELECT COUNT(*) FROM student"));
        m.put("teachers", DbUtil.count(
                "SELECT COUNT(*) FROM teacher WHERE status = 'ACTIVE'"));
        m.put("classes", DbUtil.count("SELECT COUNT(*) FROM classes"));
        m.put("teachersPresentToday", DbUtil.count(
                "SELECT COUNT(*) FROM teacher_attendance "
              + "WHERE attendance_date = TRUNC(SYSDATE) AND status = 'P'"));
        m.put("timetableEntries", DbUtil.count("SELECT COUNT(*) FROM timetable"));

        Map<String, Object> fees = new FeeDao().summary();
        m.put("feesPaidAmount", fees.get("paidAmount"));
        m.put("feesUnpaidAmount", fees.get("unpaidAmount"));
        m.put("feesUnpaidCount", fees.get("unpaidCount"));
        m.put("feesOverdueCount", fees.get("overdueCount"));

        List<Map<String, Object>> summary = DbUtil.query(
                "SELECT c.class_id, c.class_name, t.full_name AS teacher_name, "
              + "(SELECT COUNT(*) FROM student s WHERE s.class_id = c.class_id) AS student_count "
              + "FROM classes c LEFT JOIN teacher t ON t.teacher_id = c.teacher_id "
              + "ORDER BY c.class_name");
        m.put("classSummary", summary);
        return m;
    }
}
