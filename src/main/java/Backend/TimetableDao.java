
package Backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    // ------------------------------------------------------------------
    // Additions for the dashboards (joined names, validation helpers).
    // The original methods above are unchanged.
    // ------------------------------------------------------------------

    private static final String DETAIL_SELECT =
            "SELECT t.timetable_id, t.class_id, c.class_name, t.subject_id, "
          + "s.subject_name, t.teacher_id, tc.full_name AS teacher_name, "
          + "t.day_of_week, t.start_time, t.end_time "
          + "FROM timetable t "
          + "JOIN classes c ON c.class_id = t.class_id "
          + "JOIN subject s ON s.subject_id = t.subject_id "
          + "JOIN teacher tc ON tc.teacher_id = t.teacher_id ";

    private static final String DAY_ORDER =
            "ORDER BY CASE t.day_of_week WHEN 'MONDAY' THEN 1 WHEN 'TUESDAY' THEN 2 "
          + "WHEN 'WEDNESDAY' THEN 3 WHEN 'THURSDAY' THEN 4 WHEN 'FRIDAY' THEN 5 "
          + "ELSE 6 END, t.start_time, c.class_name";

    /** Timetable rows with class, subject and teacher names. 0 = no filter. */
    public List<Map<String, Object>> listDetailed(int classId, int teacherId)
            throws SQLException {
        StringBuilder sql = new StringBuilder(DETAIL_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (classId > 0) {
            sql.append("AND t.class_id = ? ");
            params.add(classId);
        }
        if (teacherId > 0) {
            sql.append("AND t.teacher_id = ? ");
            params.add(teacherId);
        }
        sql.append(DAY_ORDER);
        return DbUtil.query(sql.toString(), params.toArray());
    }

    /** True when the teacher is assigned to this class and subject (active teacher). */
    public boolean isAssigned(int classId, int subjectId, int teacherId)
            throws SQLException {
        return DbUtil.count(
                "SELECT COUNT(*) FROM teacher_assignment ta "
              + "JOIN teacher t ON t.teacher_id = ta.teacher_id "
              + "WHERE ta.class_id = ? AND ta.subject_id = ? "
              + "AND ta.teacher_id = ? AND t.status = 'ACTIVE'",
                classId, subjectId, teacherId) > 0;
    }

    /**
     * Finds a slot of the same class (column = "class_id") or the same
     * teacher (column = "teacher_id") that overlaps the given time range.
     * excludeId is the entry being edited (0 when adding).
     */
    public Map<String, Object> findOverlap(String column, int id, String day,
                                           String start, String end, int excludeId)
            throws SQLException {
        if (!"class_id".equals(column) && !"teacher_id".equals(column)) {
            throw new IllegalArgumentException("Invalid column");
        }
        return DbUtil.one(
                DETAIL_SELECT + "WHERE t." + column + " = ? AND t.day_of_week = ? "
              + "AND t.start_time < ? AND t.end_time > ? AND t.timetable_id <> ? "
              + "ORDER BY t.start_time",
                id, day, end, start, excludeId);
    }
}
