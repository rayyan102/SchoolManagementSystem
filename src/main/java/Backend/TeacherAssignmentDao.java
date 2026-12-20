package Backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TeacherAssignmentDao {

    // Row se TeacherAssignment object banana
    private TeacherAssignment mapRow(ResultSet rs) throws SQLException {
        return new TeacherAssignment(
                rs.getInt("assignment_id"),
                rs.getInt("teacher_id"),
                rs.getInt("class_id"),
                rs.getInt("subject_id")
        );
    }

    // 1. Teacher ko class + subject assign karna (Admin)
    //    Sirf ACTIVE teacher assign hota hai. Ek class ke ek subject ka ek hi teacher ho sakta hai.
    public boolean assignTeacher(int teacherId, int classId, int subjectId) {

        String sql = "INSERT INTO teacher_assignment (teacher_id, class_id, subject_id) "
                   + "SELECT teacher_id, ?, ? FROM teacher "
                   + "WHERE teacher_id = ? AND status = 'ACTIVE'";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, classId);
                ps.setInt(2, subjectId);
                ps.setInt(3, teacherId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Teacher Assigned Successfully!");
                } else {
                    System.out.println("Teacher nahi mila ya Active nahi hai!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Teacher Assignment Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 2. Assignment hatana (Admin)
    public boolean removeAssignment(int assignmentId) {

        String sql = "DELETE FROM teacher_assignment WHERE assignment_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, assignmentId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Assignment Removed Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Assignment Remove Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 3. Ek teacher ki saari assignments
    public List<TeacherAssignment> getAssignmentsByTeacher(int teacherId) {

        List<TeacherAssignment> list = new ArrayList<>();

        String sql = "SELECT assignment_id, teacher_id, class_id, subject_id "
                   + "FROM teacher_assignment WHERE teacher_id = ? ORDER BY assignment_id";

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

    // 4. Ek class ki saari assignments
    public List<TeacherAssignment> getAssignmentsByClass(int classId) {

        List<TeacherAssignment> list = new ArrayList<>();

        String sql = "SELECT assignment_id, teacher_id, class_id, subject_id "
                   + "FROM teacher_assignment WHERE class_id = ? ORDER BY assignment_id";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return list;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, classId);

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

    // 5. Admin ke liye sab assignments naamon ke saath (Class - Subject - Teacher)
    public List<String> getAllAssignmentDetails() {

        List<String> list = new ArrayList<>();

        String sql = "SELECT ta.assignment_id, c.class_name, s.subject_name, t.full_name "
                   + "FROM teacher_assignment ta "
                   + "JOIN classes c ON ta.class_id = c.class_id "
                   + "JOIN subject s ON ta.subject_id = s.subject_id "
                   + "JOIN teacher t ON ta.teacher_id = t.teacher_id "
                   + "ORDER BY ta.assignment_id";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return list;
            }

            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    list.add(rs.getInt("assignment_id") + " | "
                           + rs.getString("class_name") + " - "
                           + rs.getString("subject_name") + " - "
                           + rs.getString("full_name"));
                }
            }

        } catch (SQLException e) {

            System.out.println(e.getMessage());
        }

        return list;
    }

}
