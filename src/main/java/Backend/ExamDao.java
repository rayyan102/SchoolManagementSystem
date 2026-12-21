package Backend;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Exams and their results (tables exam and result). */
public class ExamDao {

    private static final String EXAM_SELECT =
            "SELECT e.exam_id, e.exam_name, e.class_id, c.class_name, e.subject_id, "
          + "s.subject_name, e.exam_date, e.total_marks, e.created_by_teacher_id, "
          + "(SELECT COUNT(*) FROM result r WHERE r.exam_id = e.exam_id) AS results_count "
          + "FROM exam e JOIN classes c ON c.class_id = e.class_id "
          + "JOIN subject s ON s.subject_id = e.subject_id ";

    public List<Map<String, Object>> listByTeacher(int teacherId) throws SQLException {
        return DbUtil.query(EXAM_SELECT
                + "WHERE e.created_by_teacher_id = ? "
                + "ORDER BY e.exam_date DESC, e.exam_id DESC", teacherId);
    }

    public Map<String, Object> get(int examId) throws SQLException {
        return DbUtil.one(EXAM_SELECT + "WHERE e.exam_id = ?", examId);
    }

    public boolean create(String name, int classId, int subjectId, LocalDate date,
                          int totalMarks, int teacherId) throws SQLException {
        return DbUtil.update(
                "INSERT INTO exam (exam_name, class_id, subject_id, exam_date, "
              + "total_marks, created_by_teacher_id) VALUES (?, ?, ?, ?, ?, ?)",
                name, classId, subjectId, date, totalMarks, teacherId) > 0;
    }

    /** Name, date and total marks can change; class and subject stay fixed. */
    public boolean update(int examId, String name, LocalDate date, int totalMarks)
            throws SQLException {
        return DbUtil.update(
                "UPDATE exam SET exam_name = ?, exam_date = ?, total_marks = ? "
              + "WHERE exam_id = ?", name, date, totalMarks, examId) > 0;
    }

    /** Highest obtained mark saved for the exam (0 when none). */
    public double highestMark(int examId) throws SQLException {
        Map<String, Object> row = DbUtil.one(
                "SELECT NVL(MAX(obtained_marks), 0) AS max_mark FROM result WHERE exam_id = ?",
                examId);
        return ((Number) row.get("maxMark")).doubleValue();
    }

    public void delete(int examId) throws SQLException {
        DbUtil.tx(con -> {
            DbUtil.update(con, "DELETE FROM result WHERE exam_id = ?", examId);
            DbUtil.update(con, "DELETE FROM exam WHERE exam_id = ?", examId);
            return null;
        });
    }

    /** Every student of the exam's class with the saved mark (null = no result). */
    public List<Map<String, Object>> resultSheet(int examId, int classId)
            throws SQLException {
        return DbUtil.query(
                "SELECT s.student_id, s.full_name, r.obtained_marks, r.grade "
              + "FROM student s LEFT JOIN result r "
              + "ON r.student_id = s.student_id AND r.exam_id = ? "
              + "WHERE s.class_id = ? ORDER BY s.student_id",
                examId, classId);
    }

    /**
     * Saves marks: blank mark deletes the result, otherwise insert or update.
     * Marks are checked by the caller to be between 0 and total.
     */
    public int saveResults(int examId, double total, List<Integer> studentIds,
                           List<Double> marks) throws SQLException {
        return DbUtil.tx(con -> {
            int saved = 0;
            for (int i = 0; i < studentIds.size(); i++) {
                Double mark = marks.get(i);
                if (mark == null) {
                    DbUtil.update(con,
                            "DELETE FROM result WHERE student_id = ? AND exam_id = ?",
                            studentIds.get(i), examId);
                    continue;
                }
                BigDecimal value = BigDecimal.valueOf(mark).setScale(2, RoundingMode.HALF_UP);
                String grade = Api.grade(value.doubleValue(), total);
                int updated = DbUtil.update(con,
                        "UPDATE result SET obtained_marks = ?, grade = ? "
                      + "WHERE student_id = ? AND exam_id = ?",
                        value, grade, studentIds.get(i), examId);
                if (updated == 0) {
                    DbUtil.update(con,
                            "INSERT INTO result (student_id, exam_id, obtained_marks, grade) "
                          + "VALUES (?, ?, ?, ?)",
                            studentIds.get(i), examId, value, grade);
                }
                saved++;
            }
            return saved;
        });
    }
}
