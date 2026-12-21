package Backend;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/**
 * Teacher dashboard API. The teacher is taken from the session; every class,
 * student and exam is checked against that teacher before it is read or saved.
 */
@WebServlet("/teacher/api")
public class TeacherApiServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    private final AccessDao access = new AccessDao();
    private final StudentAttendanceDao attendanceDao = new StudentAttendanceDao();
    private final TimetableDao timetableDao = new TimetableDao();
    private final ExamDao examDao = new ExamDao();
    private final ReportDao reportDao = new ReportDao();

    @Override
    protected String role() {
        return "TEACHER";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        int teacherId = ctx.profileId();

        switch (action) {
            case "me":
                Map<String, Object> me = DbUtil.one(
                    "SELECT t.teacher_id AS id, t.full_name AS name, t.phone, u.email "
                  + "FROM teacher t JOIN users u ON u.user_id = t.user_id "
                  + "WHERE t.teacher_id = ?", teacherId);
                me.put("phone", Api.phoneText(me.get("phone")));
                return me;
            case "dashboard":
                return dashboard(teacherId);
            case "classes":
                return access.classesOf(teacherId);
            case "students":
                return students(ctx, teacherId);
            case "getAttendance":
                return getAttendance(ctx, teacherId);
            case "saveAttendance":
                ctx.requirePost();
                return saveAttendance(ctx, teacherId);
            case "timetable":
                return timetableDao.listDetailed(0, teacherId);
            case "getExams":
                return examDao.listByTeacher(teacherId);
            case "saveExam":
                ctx.requirePost();
                return saveExam(ctx, teacherId);
            case "deleteExam":
                ctx.requirePost();
                examDao.delete(ownExam(ctx, teacherId).examId);
                return Api.ok("Exam and its results were deleted.");
            case "getResults":
                return getResults(ctx, teacherId);
            case "saveResults":
                ctx.requirePost();
                return saveResults(ctx, teacherId);
            case "report":
                return classReport(ctx, teacherId);
            case "studentReport":
                return studentReport(ctx, teacherId);
            default:
                throw Api.bad("Invalid action.");
        }
    }

    // ---------- helpers ----------
    private void requireClass(int teacherId, int classId) throws Exception {
        if (!access.canAccessClass(teacherId, classId)) {
            throw new Api.ApiException(403, "This class is not assigned to you.");
        }
    }

    private static final class ExamRef {
        int examId;
        int classId;
        double total;
    }

    private ExamRef ownExam(Ctx ctx, int teacherId) throws Exception {
        int examId = Api.intParam(ctx.req, "examId", "Exam");
        Map<String, Object> exam = examDao.get(examId);
        if (exam == null) {
            throw Api.bad("Exam not found.");
        }
        if (((Number) exam.get("createdByTeacherId")).intValue() != teacherId) {
            throw new Api.ApiException(403, "This exam was not created by you.");
        }
        ExamRef ref = new ExamRef();
        ref.examId = examId;
        ref.classId = ((Number) exam.get("classId")).intValue();
        ref.total = ((Number) exam.get("totalMarks")).doubleValue();
        return ref;
    }

    private LocalDate pastOrToday(Ctx ctx) {
        LocalDate date = Api.dateParam(ctx.req, "date", "Date");
        if (date.isAfter(LocalDate.now())) {
            throw Api.bad("Attendance cannot be marked for a future date.");
        }
        return date;
    }

    // ---------- dashboard ----------
    private Object dashboard(int teacherId) throws Exception {
        List<Map<String, Object>> classes = access.classesOf(teacherId);
        long students = 0;
        for (Map<String, Object> c : classes) {
            students += ((Number) c.get("studentCount")).longValue();
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("classes", classes.size());
        m.put("students", students);
        m.put("subjects", DbUtil.count(
                "SELECT COUNT(DISTINCT subject_id) FROM teacher_assignment "
              + "WHERE teacher_id = ?", teacherId));
        m.put("periodsPerWeek", DbUtil.count(
                "SELECT COUNT(*) FROM timetable WHERE teacher_id = ?", teacherId));
        m.put("attendanceMarkedToday", DbUtil.count(
                "SELECT COUNT(*) FROM student_attendance WHERE marked_by_teacher_id = ? "
              + "AND attendance_date = TRUNC(SYSDATE)", teacherId));
        return m;
    }

    // ---------- classes, students, attendance ----------
    private Object students(Ctx ctx, int teacherId) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        requireClass(teacherId, classId);
        return DbUtil.query(
                "SELECT s.student_id, s.full_name, s.gender, s.date_of_birth "
              + "FROM student s WHERE s.class_id = ? ORDER BY s.student_id", classId);
    }

    private Object getAttendance(Ctx ctx, int teacherId) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        LocalDate date = Api.dateParam(ctx.req, "date", "Date");
        requireClass(teacherId, classId);
        return attendanceDao.sheet(classId, date);
    }

    private Object saveAttendance(Ctx ctx, int teacherId) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        LocalDate date = pastOrToday(ctx);
        requireClass(teacherId, classId);

        List<Map<String, Object>> entries = Api.jsonList(ctx.req, "entries");
        if (entries.isEmpty()) {
            throw Api.bad("There is no student to save.");
        }
        List<Integer> ids = new ArrayList<>();
        List<String> statuses = new ArrayList<>();
        for (Map<String, Object> e : entries) {
            int studentId = Api.num(e, "studentId");
            if (!access.studentInClass(studentId, classId)) {
                throw Api.bad("Student " + studentId + " is not in this class.");
            }
            ids.add(studentId);
            statuses.add(Api.status(Api.text(e, "status")));
        }
        int saved = attendanceDao.saveAll(classId, date, ids, statuses, teacherId);
        return Api.ok("Attendance saved for " + saved + " student(s) on " + date + ".");
    }

    // ---------- exams and results ----------
    private Object saveExam(Ctx ctx, int teacherId) throws Exception {
        String name = Api.name(Api.str(ctx.req, "examName"), "Exam name", 80);
        LocalDate date = Api.dateParam(ctx.req, "examDate", "Exam date");
        int total = Api.intParam(ctx.req, "totalMarks", "Total marks");
        if (total < 1 || total > 999) {
            throw Api.bad("Total marks must be between 1 and 999.");
        }

        if (Api.optInt(ctx.req, "examId") > 0) {
            ExamRef exam = ownExam(ctx, teacherId);
            if (examDao.highestMark(exam.examId) > total) {
                throw Api.bad("Total marks cannot be lower than a mark already saved.");
            }
            examDao.update(exam.examId, name, date, total);
            return Api.ok("Exam updated.");
        }

        int classId = Api.intParam(ctx.req, "classId", "Class");
        int subjectId = Api.intParam(ctx.req, "subjectId", "Subject");
        if (!access.teachesSubject(teacherId, classId, subjectId)) {
            throw new Api.ApiException(403,
                    "You are not assigned to this subject in this class.");
        }
        examDao.create(name, classId, subjectId, date, total, teacherId);
        return Api.ok("Exam created.");
    }

    private Object getResults(Ctx ctx, int teacherId) throws Exception {
        ExamRef exam = ownExam(ctx, teacherId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("exam", examDao.get(exam.examId));
        out.put("students", examDao.resultSheet(exam.examId, exam.classId));
        return out;
    }

    private Object saveResults(Ctx ctx, int teacherId) throws Exception {
        ExamRef exam = ownExam(ctx, teacherId);
        List<Map<String, Object>> entries = Api.jsonList(ctx.req, "entries");

        List<Integer> ids = new ArrayList<>();
        List<Double> marks = new ArrayList<>();
        for (Map<String, Object> e : entries) {
            int studentId = Api.num(e, "studentId");
            if (!access.studentInClass(studentId, exam.classId)) {
                throw Api.bad("Student " + studentId + " is not in this exam's class.");
            }
            Object raw = e.get("marks");
            Double mark = null;
            if (raw instanceof Number n) {
                mark = n.doubleValue();
            } else if (raw instanceof String s && !s.isBlank()) {
                try {
                    mark = Double.parseDouble(s.trim());
                } catch (NumberFormatException ex) {
                    throw Api.bad("Marks must be numbers.");
                }
            }
            if (mark != null && (mark < 0 || mark > exam.total)) {
                throw Api.bad("Marks must be between 0 and " + (int) exam.total + ".");
            }
            ids.add(studentId);
            marks.add(mark);
        }
        int saved = examDao.saveResults(exam.examId, exam.total, ids, marks);
        return Api.ok("Results saved for " + saved + " student(s).");
    }

    // ---------- reports ----------
    private static Double percent(long part, long whole) {
        return whole == 0 ? null : Math.round(part * 1000.0 / whole) / 10.0;
    }

    private Object classReport(Ctx ctx, int teacherId) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        requireClass(teacherId, classId);
        LocalDate from = ReportDao.periodStart(Api.str(ctx.req, "period"));

        Map<Object, Map<String, Object>> results = new HashMap<>();
        for (Map<String, Object> r : reportDao.resultsByClass(classId, from)) {
            results.put(r.get("studentId"), r);
        }
        List<Map<String, Object>> rows = reportDao.attendanceByClass(classId, from);
        for (Map<String, Object> row : rows) {
            long p = ((Number) row.get("presentDays")).longValue();
            long a = ((Number) row.get("absentDays")).longValue();
            long l = ((Number) row.get("leaveDays")).longValue();
            row.put("attendancePercent", percent(p, p + a + l));
            Map<String, Object> r = results.get(row.get("studentId"));
            row.put("exams", r == null ? 0 : r.get("exams"));
            row.put("avgPercent", r == null ? null : r.get("avgPercent"));
        }
        return rows;
    }

    private Object studentReport(Ctx ctx, int teacherId) throws Exception {
        int studentId = Api.intParam(ctx.req, "studentId", "Student");
        Map<String, Object> student = DbUtil.one(
                "SELECT s.student_id, s.full_name, s.class_id, c.class_name "
              + "FROM student s JOIN classes c ON c.class_id = s.class_id "
              + "WHERE s.student_id = ?", studentId);
        if (student == null) {
            throw Api.bad("Student not found.");
        }
        requireClass(teacherId, ((Number) student.get("classId")).intValue());

        LocalDate from = ReportDao.periodStart(Api.str(ctx.req, "period"));
        Map<String, Object> totals = reportDao.attendanceTotals(studentId, from);
        long p = ((Number) totals.get("presentDays")).longValue();
        long a = ((Number) totals.get("absentDays")).longValue();
        long l = ((Number) totals.get("leaveDays")).longValue();
        totals.put("attendancePercent", percent(p, p + a + l));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("student", student);
        out.put("attendance", totals);
        out.put("attendanceList", reportDao.attendanceList(studentId, from));
        out.put("results", reportDao.resultsOfStudent(studentId, from));
        return out;
    }
}
