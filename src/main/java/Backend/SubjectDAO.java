package Backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SubjectDAO {

    // Creating Subject object from database row
    private Subject mapRow(ResultSet rs) throws SQLException {

        return new Subject(
                rs.getInt("subject_id"),
                rs.getString("subject_name")
        );
    }

    // 1. Add new subject
    public boolean addSubject(String subjectName) {

        String sql = "INSERT INTO subject (subject_name) VALUES (?)";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, subjectName);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Subject Added Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Subject Addition Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 2. Search subject through ID
    public Subject getSubjectById(int subjectId) {

        String sql = "SELECT subject_id, subject_name "
                   + "FROM subject WHERE subject_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return null;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, subjectId);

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

    // 3. View all subjects
    public List<Subject> getAllSubjects() {

        List<Subject> list = new ArrayList<>();

        String sql = "SELECT subject_id, subject_name "
                   + "FROM subject ORDER BY subject_id";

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

    // 4. Update subject name
    public boolean updateSubject(int subjectId, String subjectName) {

        String sql = "UPDATE subject SET subject_name = ? "
                   + "WHERE subject_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, subjectName);
                ps.setInt(2, subjectId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Subject Updated Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Subject Update Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

}
