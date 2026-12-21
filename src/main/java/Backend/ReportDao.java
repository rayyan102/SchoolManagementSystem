package Backend;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Read-only queries for attendance summaries, results and reports. */
public class ReportDao {

    /** Start date for a period name: week (7 days), month (30 days) or all. */
    public static LocalDate periodStart(String period) {
        LocalDate today = LocalDate.now();
        if ("week".equals(period)) {
            return today.minusDays(6);
        }
        if ("month".equals(period)) {
            return today.minusDays(29);
        }
        return LocalDate.of(2000, 1, 1);
    }

    /** Present / absent / leave counts of each student of a class since a date. */
    public List<Map<String, Object>> attendanceByClass(int classId, LocalDate from)
            throws SQLException {
        return DbUtil.query(
                "SELECT s.student_id, s.full_name, "
              + "SUM(CASE WHEN a.status = 'P' THEN 1 ELSE 0 END) AS present_days, "
              + "SUM(CASE WHEN a.status = 'A' THEN 1 ELSE 0 END) AS absent_days, "
              + "SUM(CASE WHEN a.status = 'L' THEN 1 ELSE 0 END) AS leave_days "
              + "FROM student s LEFT JOIN student_attendance a "
              + "ON a.student_id = s.student_id AND a.attendance_date >= ? "
              + "WHERE s.class_id = ? "
              + "GROUP BY s.student_id, s.full_name ORDER BY s.student_id",
                from, classId);
    }

    /** Exam count and average percentage of each student of a class since a date. */
    public List<Map<String, Object>> resultsByClass(int classId, LocalDate from)
            throws SQLException {
        return DbUtil.query(
                "SELECT r.student_id, COUNT(*) AS exams, "
              + "ROUND(AVG(r.obtained_marks * 100 / e.total_marks), 1) AS avg_percent "
              + "FROM result r JOIN exam e ON e.exam_id = r.exam_id "
              + "JOIN student s ON s.student_id = r.student_id "
              + "WHERE s.class_id = ? AND e.exam_date >= ? GROUP BY r.student_id",
                classId, from);
    }

    /** Attendance counts of one student since a date. */
    public Map<String, Object> attendanceTotals(int studentId, LocalDate from)
            throws SQLException {
        return DbUtil.one(
                "SELECT NVL(SUM(CASE WHEN status = 'P' THEN 1 ELSE 0 END), 0) AS present_days, "
              + "NVL(SUM(CASE WHEN status = 'A' THEN 1 ELSE 0 END), 0) AS absent_days, "
              + "NVL(SUM(CASE WHEN status = 'L' THEN 1 ELSE 0 END), 0) AS leave_days "
              + "FROM student_attendance WHERE student_id = ? AND attendance_date >= ?",
                studentId, from);
    }

    public List<Map<String, Object>> attendanceList(int studentId, LocalDate from)
            throws SQLException {
        return DbUtil.query(
                "SELECT a.attendance_date, a.status, t.full_name AS marked_by "
              + "FROM student_attendance a JOIN teacher t "
              + "ON t.teacher_id = a.marked_by_teacher_id "
              + "WHERE a.student_id = ? AND a.attendance_date >= ? "
              + "ORDER BY a.attendance_date DESC",
                studentId, from);
    }

    /** Results of a student from the existing view student_report_vw. */
    public List<Map<String, Object>> resultsOfStudent(int studentId, LocalDate from)
            throws SQLException {
        return DbUtil.query(
                "SELECT subject_name, exam_name, exam_date, total_marks, "
              + "obtained_marks, grade, "
              + "ROUND(obtained_marks * 100 / total_marks, 1) AS percent "
              + "FROM student_report_vw WHERE student_id = ? AND exam_date >= ? "
              + "ORDER BY exam_date DESC, subject_name",
                studentId, from);
    }
}
