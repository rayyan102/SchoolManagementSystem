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

public class TeacherAttendanceDao {

    // Status sirf P / A / L ho sakta hai
    private boolean isValidStatus(String status) {
        return "P".equals(status) || "A".equals(status) || "L".equals(status);
    }

    // Row se TeacherAttendance object banana
    private TeacherAttendance mapRow(ResultSet rs) throws SQLException {
        return new TeacherAttendance(
                rs.getInt("attendance_id"),
                rs.getInt("teacher_id"),
                rs.getDate("attendance_date").toLocalDate(),
                rs.getString("status"),
                rs.getInt("admin_id")
        );
    }

    // 1. Teacher ki attendance mark karna (Admin)
    public boolean markAttendance(int teacherId, LocalDate date, String status, int adminId) {

        if (!isValidStatus(status)) {
            System.out.println("Status sirf P, A ya L ho sakta hai!");
            return false;
        }

        String sql = "INSERT INTO teacher_attendance "
                   + "(teacher_id, attendance_date, status, admin_id) VALUES (?, ?, ?, ?)";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, teacherId);
                ps.setDate(2, Date.valueOf(date));
                ps.setString(3, status);
                ps.setInt(4, adminId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Teacher Attendance Marked Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Teacher Attendance Marking Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 2. Ghalat attendance theek karna (Admin)
    public boolean updateAttendance(int attendanceId, String status) {

        if (!isValidStatus(status)) {
            System.out.println("Status sirf P, A ya L ho sakta hai!");
            return false;
        }

        String sql = "UPDATE teacher_attendance SET status = ? WHERE attendance_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, status);
                ps.setInt(2, attendanceId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Teacher Attendance Updated Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Teacher Attendance Update Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 3. Ek teacher ki poori attendance
    public List<TeacherAttendance> getAttendanceByTeacher(int teacherId) {

        List<TeacherAttendance> list = new ArrayList<>();

        String sql = "SELECT attendance_id, teacher_id, attendance_date, status, admin_id "
                   + "FROM teacher_attendance WHERE teacher_id = ? "
                   + "ORDER BY attendance_date DESC";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return list;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, teacherId);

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

    // 4. Ek din ki sab teachers ki attendance (Admin)
    public List<TeacherAttendance> getAttendanceByDate(LocalDate date) {

        List<TeacherAttendance> list = new ArrayList<>();

        String sql = "SELECT attendance_id, teacher_id, attendance_date, status, admin_id "
                   + "FROM teacher_attendance WHERE attendance_date = ? ORDER BY teacher_id";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return list;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setDate(1, Date.valueOf(date));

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
    // Additions: save a whole day in one transaction (insert or update).
    // ------------------------------------------------------------------

    /** Active teachers with their status for the date (null when not marked). */
    public List<Map<String, Object>> listForDate(LocalDate date) throws SQLException {
        return DbUtil.query(
                "SELECT t.teacher_id, t.full_name, a.status "
              + "FROM teacher t LEFT JOIN teacher_attendance a "
              + "ON a.teacher_id = t.teacher_id AND a.attendance_date = ? "
              + "WHERE t.status = 'ACTIVE' ORDER BY t.teacher_id",
                date);
    }

    public int saveAll(LocalDate date, List<Integer> teacherIds, List<String> statuses,
                       int adminId) throws SQLException {
        return DbUtil.tx(con -> {
            int saved = 0;
            for (int i = 0; i < teacherIds.size(); i++) {
                int updated = DbUtil.update(con,
                        "UPDATE teacher_attendance SET status = ?, admin_id = ? "
                      + "WHERE teacher_id = ? AND attendance_date = ?",
                        statuses.get(i), adminId, teacherIds.get(i), date);
                if (updated == 0) {
                    DbUtil.update(con,
                            "INSERT INTO teacher_attendance "
                          + "(teacher_id, attendance_date, status, admin_id) "
                          + "VALUES (?, ?, ?, ?)",
                            teacherIds.get(i), date, statuses.get(i), adminId);
                }
                saved++;
            }
            return saved;
        });
    }
}
