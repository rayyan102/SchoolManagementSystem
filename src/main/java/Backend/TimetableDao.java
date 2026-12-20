
package Backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TimetableDao {

    // Creating Timetable object from database row
    private Timetable mapRow(ResultSet rs) throws SQLException {

        return new Timetable(
                rs.getInt("timetable_id"),
                rs.getInt("class_id"),
                rs.getInt("subject_id"),
                rs.getInt("teacher_id"),
                rs.getString("day_of_week"),
                rs.getString("start_time"),
                rs.getString("end_time")
        );
    }

    // 1. Add new timetable
    public boolean addTimetable(int classId, int subjectId,
                                int teacherId, String dayOfWeek,
                                String startTime, String endTime) {

        String sql = "INSERT INTO timetable "
                   + "(class_id, subject_id, teacher_id, day_of_week, start_time, end_time) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, classId);
                ps.setInt(2, subjectId);
                ps.setInt(3, teacherId);
                ps.setString(4, dayOfWeek.toUpperCase());
                ps.setString(5, startTime);
                ps.setString(6, endTime);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Timetable Added Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Timetable Addition Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 2. Search timetable through ID
    public Timetable getTimetableById(int timetableId) {

        String sql = "SELECT * FROM timetable WHERE timetable_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return null;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, timetableId);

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

    // 3. View all timetable records
    public List<Timetable> getAllTimetables() {

        List<Timetable> list = new ArrayList<>();

        String sql = "SELECT * FROM timetable ORDER BY timetable_id";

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

    // 4. View timetable of a particular class
    public List<Timetable> getTimetableByClassId(int classId) {

        List<Timetable> list = new ArrayList<>();

        String sql = "SELECT * FROM timetable "
                   + "WHERE class_id = ? "
                   + "ORDER BY day_of_week, start_time";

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

    // 5. Update timetable
    public boolean updateTimetable(int timetableId, int classId,
                                   int subjectId, int teacherId,
                                   String dayOfWeek, String startTime,
                                   String endTime) {

        String sql = "UPDATE timetable SET "
                   + "class_id = ?, subject_id = ?, teacher_id = ?, "
                   + "day_of_week = ?, start_time = ?, end_time = ? "
                   + "WHERE timetable_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, classId);
                ps.setInt(2, subjectId);
                ps.setInt(3, teacherId);
                ps.setString(4, dayOfWeek.toUpperCase());
                ps.setString(5, startTime);
                ps.setString(6, endTime);
                ps.setInt(7, timetableId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Timetable Updated Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Timetable Update Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

    // 6. Delete timetable
    public boolean deleteTimetable(int timetableId) {

        String sql = "DELETE FROM timetable WHERE timetable_id = ?";

        try (Connection con = DataBaseConnection.getConnection()) {

            if (con == null) {
                return false;
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, timetableId);

                boolean done = ps.executeUpdate() > 0;

                if (done) {
                    System.out.println("Timetable Deleted Successfully!");
                }

                return done;
            }

        } catch (SQLException e) {

            System.out.println("Timetable Delete Failed!");
            System.out.println(e.getMessage());

            return false;
        }
    }

}
