package Backend;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ClassesDao {

    // Row se Classes object banana (teacher NULL ho to 0 aata hai)
    private Classes mapRow(ResultSet rs) throws SQLException {
        return new Classes(
                rs.getInt("class_id"),
                rs.getString("class_name"),
                rs.getInt("teacher_id")
        );
    }

    // teacherId 0 ho to class teacher NULL
    private void setTeacherId(PreparedStatement ps, int index, int teacherId) throws SQLException {
        if (teacherId > 0) {
            ps.setInt(index, teacherId);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }

    // 1. Nayi class banana (Admin)
    public boolean addClass(String className, int teacherId) {

        String sql = "INSERT INTO classes (class_name, teacher_id) VALUES (?, ?)";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, className);
                setTeacherId(ps, 2, teacherId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Class Added Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Class Add Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 2. Class teacher assign / change karna (Admin)
    public boolean assignClassTeacher(int classId, int teacherId) {

        String sql = "UPDATE classes SET teacher_id = ? WHERE class_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                setTeacherId(ps, 1, teacherId);
                ps.setInt(2, classId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Class Teacher Assigned Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Class Teacher Assign Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 3. Class ko id se dhundna
    public Classes getClassById(int classId) {

        String sql = "SELECT class_id, class_name, teacher_id FROM classes WHERE class_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return null;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, classId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
            }

        } catch (SQLException e) {

            System.out.println(e.getMessage());
        }

        return null;
    }

    // 4. Sab classes dekhna (Admin)
    public List<Classes> getAllClasses() {

        List<Classes> list = new ArrayList<>();

        String sql = "SELECT class_id, class_name, teacher_id FROM classes ORDER BY class_id";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return list;
            }

            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {

            System.out.println(e.getMessage());
        }

        return list;
    }

}
