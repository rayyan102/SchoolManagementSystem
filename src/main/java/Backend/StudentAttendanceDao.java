package Backend;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StudentAttendanceDao {

    // Status sirf P / A / L ho sakta hai
    private boolean isValidStatus(String status) {
        return "P".equals(status) || "A".equals(status) || "L".equals(status);
    }

    // Row se StudentAttendance object banana
    private StudentAttendance mapRow(ResultSet rs) throws SQLException {
        return new StudentAttendance(
                rs.getInt("attendance_id"),
                rs.getInt("student_id"),
                rs.getInt("class_id"),
                rs.getDate("attendance_date").toLocalDate(),
                rs.getString("status"),
                rs.getInt("marked_by_teacher_id")
        );
    }

    // 1. Attendance mark karna (Teacher)
    public boolean markAttendance(int studentId, int classId, LocalDate date,
                                  String status, int teacherId) {

        if (!isValidStatus(status)) {
            System.out.println("Status sirf P, A ya L ho sakta hai!");
            return false;
        }

        String sql = "INSERT INTO student_attendance "
                   + "(student_id, class_id, attendance_date, status, marked_by_teacher_id) "
                   + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, studentId);
                ps.setInt(2, classId);
                ps.setDate(3, Date.valueOf(date));
                ps.setString(4, status);
                ps.setInt(5, teacherId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Attendance Marked Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Attendance Marking Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 2. Ghalat attendance theek karna (Teacher)
    public boolean updateAttendance(int attendanceId, String status) {

        if (!isValidStatus(status)) {
            System.out.println("Status sirf P, A ya L ho sakta hai!");
            return false;
        }

        String sql = "UPDATE student_attendance SET status = ? WHERE attendance_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, status);
                ps.setInt(2, attendanceId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Attendance Updated Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Attendance Update Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 3. Student ki poori attendance (Student dashboard)
    public List<StudentAttendance> getAttendanceByStudent(int studentId) {

        List<StudentAttendance> list = new ArrayList<>();

        String sql = "SELECT attendance_id, student_id, class_id, attendance_date, status, "
                   + "marked_by_teacher_id FROM student_attendance "
                   + "WHERE student_id = ? ORDER BY attendance_date DESC";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return list;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, studentId);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }

        } catch (SQLException e) {

            System.out.println(e.getMessage());
        }

        return list;
    }

    // 4. Kisi class ki ek din ki attendance (Teacher)
    public List<StudentAttendance> getAttendanceByClassAndDate(int classId, LocalDate date) {

        List<StudentAttendance> list = new ArrayList<>();

        String sql = "SELECT attendance_id, student_id, class_id, attendance_date, status, "
                   + "marked_by_teacher_id FROM student_attendance "
                   + "WHERE class_id = ? AND attendance_date = ? ORDER BY student_id";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return list;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, classId);
                ps.setDate(2, Date.valueOf(date));

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }

        } catch (SQLException e) {

            System.out.println(e.getMessage());
        }

        return list;
    }

    // ------------------------------------------------------------------
    // Additions: class sheet and save-all (insert or update) for teachers.
    // ------------------------------------------------------------------

    /** Every student of the class with the status for the date (null = not marked). */
    public List<Map<String, Object>> sheet(int classId, LocalDate date)
            throws SQLException {
        return DbUtil.query(
                "SELECT s.student_id, s.full_name, a.status "
              + "FROM student s LEFT JOIN student_attendance a "
              + "ON a.student_id = s.student_id AND a.attendance_date = ? "
              + "WHERE s.class_id = ? ORDER BY s.student_id",
                date, classId);
    }

    public int saveAll(int classId, LocalDate date, List<Integer> studentIds,
                       List<String> statuses, int teacherId) throws SQLException {
        return DbUtil.tx(con -> {
            int saved = 0;
            for (int i = 0; i < studentIds.size(); i++) {
                int updated = DbUtil.update(con,
                        "UPDATE student_attendance SET status = ?, class_id = ?, "
                      + "marked_by_teacher_id = ? "
                      + "WHERE student_id = ? AND attendance_date = ?",
                        statuses.get(i), classId, teacherId,
                        studentIds.get(i), date);
                if (updated == 0) {
                    DbUtil.update(con,
                            "INSERT INTO student_attendance (student_id, class_id, "
                          + "attendance_date, status, marked_by_teacher_id) "
                          + "VALUES (?, ?, ?, ?, ?)",
                            studentIds.get(i), classId, date, statuses.get(i),
                            teacherId);
                }
                saved++;
            }
            return saved;
        });
    }
}
