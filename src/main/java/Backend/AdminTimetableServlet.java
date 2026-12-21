package Backend;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/**
 * Admin: timetable management. Every entry must match a row of
 * teacher_assignment (teacher + class + subject) and may not overlap
 * another slot of the same class or the same teacher.
 */
@WebServlet("/admin/timetable")
public class AdminTimetableServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    public static final List<String> DAYS = List.of(
            "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY");

    private final TimetableDao dao = new TimetableDao();

    @Override
    protected String role() {
        return "ADMIN";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        switch (action) {
            case "getTimetable":
                return dao.listDetailed(Api.optInt(ctx.req, "classId"),
                                        Api.optInt(ctx.req, "teacherId"));
            case "getOptions":
                Map<String, Object> options = new LinkedHashMap<>();
                options.put("days", DAYS);
                options.put("assignments", DbUtil.query(
                    "SELECT ta.class_id, c.class_name, ta.teacher_id, "
                  + "t.full_name AS teacher_name, ta.subject_id, s.subject_name "
                  + "FROM teacher_assignment ta "
                  + "JOIN classes c ON c.class_id = ta.class_id "
                  + "JOIN teacher t ON t.teacher_id = ta.teacher_id "
                  + "JOIN subject s ON s.subject_id = ta.subject_id "
                  + "WHERE t.status = 'ACTIVE' "
                  + "ORDER BY c.class_name, t.full_name, s.subject_name"));
                return options;
            case "addEntry":
                ctx.requirePost();
                return save(ctx, 0);
            case "updateEntry":
                ctx.requirePost();
                return save(ctx, Api.intParam(ctx.req, "timetableId", "Timetable entry"));
            case "deleteEntry":
                ctx.requirePost();
                int id = Api.intParam(ctx.req, "timetableId", "Timetable entry");
                if (!dao.deleteTimetable(id)) {
                    throw Api.bad("Timetable entry not found.");
                }
                return Api.ok("Timetable entry deleted.");
            default:
                throw Api.bad("Invalid action.");
        }
    }

    private Object save(Ctx ctx, int timetableId) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        int teacherId = Api.intParam(ctx.req, "teacherId", "Teacher");
        int subjectId = Api.intParam(ctx.req, "subjectId", "Subject");
        String day = Api.required(ctx.req, "dayOfWeek", "Day").toUpperCase();
        String start = Api.required(ctx.req, "startTime", "Start time");
        String end = Api.required(ctx.req, "endTime", "End time");

        if (!DAYS.contains(day)) {
            throw Api.bad("Day must be Monday to Saturday.");
        }
        if (!Api.validTime(start) || !Api.validTime(end)) {
            throw Api.bad("Time must be in HH:MM format (for example 08:00).");
        }
        if (start.compareTo(end) >= 0) {
            throw Api.bad("End time must be after start time.");
        }
        if (!dao.isAssigned(classId, subjectId, teacherId)) {
            throw Api.bad("This teacher is not assigned to this subject in this class. "
                    + "Assign the teacher first.");
        }

        Map<String, Object> clash = dao.findOverlap("class_id", classId, day, start, end, timetableId);
        if (clash != null) {
            throw Api.bad("This class already has " + clash.get("subjectName") + " ("
                    + clash.get("startTime") + "-" + clash.get("endTime") + ") on "
                    + day.charAt(0) + day.substring(1).toLowerCase() + ".");
        }
        clash = dao.findOverlap("teacher_id", teacherId, day, start, end, timetableId);
        if (clash != null) {
            throw Api.bad("This teacher already teaches " + clash.get("className") + " ("
                    + clash.get("startTime") + "-" + clash.get("endTime") + ") on "
                    + day.charAt(0) + day.substring(1).toLowerCase() + ".");
        }

        boolean done = timetableId == 0
                ? dao.addTimetable(classId, subjectId, teacherId, day, start, end)
                : dao.updateTimetable(timetableId, classId, subjectId, teacherId,
                                      day, start, end);
        if (!done) {
            throw Api.bad(timetableId == 0 ? "Timetable entry could not be saved."
                                           : "Timetable entry not found.");
        }
        return Api.ok(timetableId == 0 ? "Timetable entry created."
                                       : "Timetable entry updated.");
    }
}
