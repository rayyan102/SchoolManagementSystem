package Backend;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class AccessDao {

    public boolean canAccessClass(int teacherId, int classId) throws SQLException {
        return DbUtil.count(
                "SELECT COUNT(*) FROM classes c WHERE c.class_id = ? "
              + "AND (c.teacher_id = ? OR EXISTS (SELECT 1 FROM teacher_assignment ta "
              + "WHERE ta.class_id = c.class_id AND ta.teacher_id = ?))",
                classId, teacherId, teacherId) > 0;
    }

    public boolean teachesSubject(int teacherId, int classId, int subjectId)
            throws SQLException {
        return DbUtil.count(
                "SELECT COUNT(*) FROM teacher_assignment WHERE teacher_id = ? "
              + "AND class_id = ? AND subject_id = ?",
                teacherId, classId, subjectId) > 0;
    }

    public boolean studentInClass(int studentId, int classId) throws SQLException {
        return DbUtil.count(
                "SELECT COUNT(*) FROM student WHERE student_id = ? AND class_id = ?",
                studentId, classId) > 0;
    }

    /** Classes of the teacher, each with its subjects taught by this teacher. */
    public List<Map<String, Object>> classesOf(int teacherId) throws SQLException {
        List<Map<String, Object>> classes = DbUtil.query(
                "SELECT c.class_id, c.class_name, "
              + "(SELECT COUNT(*) FROM student s WHERE s.class_id = c.class_id) AS student_count, "
              + "CASE WHEN c.teacher_id = ? THEN 1 ELSE 0 END AS is_class_teacher "
              + "FROM classes c WHERE c.teacher_id = ? "
              + "OR c.class_id IN (SELECT class_id FROM teacher_assignment WHERE teacher_id = ?) "
              + "ORDER BY c.class_name",
                teacherId, teacherId, teacherId);

        List<Map<String, Object>> subjects = DbUtil.query(
                "SELECT ta.class_id, s.subject_id, s.subject_name "
              + "FROM teacher_assignment ta JOIN subject s ON s.subject_id = ta.subject_id "
              + "WHERE ta.teacher_id = ? ORDER BY s.subject_name",
                teacherId);

        for (Map<String, Object> c : classes) {
            List<Map<String, Object>> mine = new ArrayList<>();
            for (Map<String, Object> s : subjects) {
                if (s.get("classId").equals(c.get("classId"))) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("subjectId", s.get("subjectId"));
                    item.put("subjectName", s.get("subjectName"));
                    mine.add(item);
                }
            }
            c.put("subjects", mine);
            c.put("isClassTeacher", ((Number) c.get("isClassTeacher")).intValue() == 1);
        }
        return classes;
    }
}
