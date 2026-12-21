package Backend;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/** Admin: student fees (table fee). */
@WebServlet("/admin/fees")
public class AdminFeeServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    private final FeeDao dao = new FeeDao();

    @Override
    protected String role() {
        return "ADMIN";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        switch (action) {
            case "getFees":
                String status = Api.str(ctx.req, "status");
                if (status != null) {
                    status = status.toUpperCase();
                    if (!status.equals("PAID") && !status.equals("UNPAID")) {
                        throw Api.bad("Invalid status.");
                    }
                }
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("fees", dao.list(Api.optInt(ctx.req, "studentId"),
                        Api.optInt(ctx.req, "classId"), status, null));
                out.put("summary", dao.summary());
                return out;
            case "addFee":
                ctx.requirePost();
                return addFee(ctx);
            case "addClassFees":
                ctx.requirePost();
                return addClassFees(ctx);
            case "markPaid":
                ctx.requirePost();
                LocalDate payDate = Api.optDate(ctx.req, "payDate");
                if (payDate == null) {
                    payDate = LocalDate.now();
                }
                if (payDate.isAfter(LocalDate.now())) {
                    throw Api.bad("Payment date cannot be in the future.");
                }
                if (!dao.markPaid(Api.intParam(ctx.req, "feeId", "Fee"), payDate)) {
                    throw Api.bad("Fee not found or already paid.");
                }
                return Api.ok("Fee marked as paid.");
            case "markUnpaid":
                ctx.requirePost();
                if (!dao.markUnpaid(Api.intParam(ctx.req, "feeId", "Fee"))) {
                    throw Api.bad("Fee not found or not paid.");
                }
                return Api.ok("Fee marked as unpaid.");
            case "deleteFee":
                ctx.requirePost();
                if (!dao.deleteUnpaid(Api.intParam(ctx.req, "feeId", "Fee"))) {
                    throw Api.bad("Only unpaid fees can be deleted.");
                }
                return Api.ok("Fee deleted.");
            default:
                throw Api.bad("Invalid action.");
        }
    }

    /** 2026-11 -> "November 2026" (format used by the fee_month column). */
    private String monthText(String value) {
        try {
            YearMonth ym = YearMonth.parse(value);
            return ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + ym.getYear();
        } catch (DateTimeParseException e) {
            throw Api.bad("Fee month is not valid.");
        }
    }

    private BigDecimal amount(String value) {
        try {
            BigDecimal a = new BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP);
            if (a.signum() <= 0 || a.compareTo(new BigDecimal("99999999")) > 0) {
                throw Api.bad("Amount must be greater than 0.");
            }
            return a;
        } catch (NumberFormatException e) {
            throw Api.bad("Amount is not valid.");
        }
    }

    private Object addFee(Ctx ctx) throws Exception {
        int studentId = Api.intParam(ctx.req, "studentId", "Student");
        String month = monthText(Api.required(ctx.req, "month", "Fee month"));
        BigDecimal amount = amount(Api.required(ctx.req, "amount", "Amount"));
        LocalDate due = Api.dateParam(ctx.req, "dueDate", "Due date");

        if (DbUtil.count("SELECT COUNT(*) FROM student WHERE student_id = ?", studentId) == 0) {
            throw Api.bad("Student not found.");
        }
        if (dao.exists(studentId, month)) {
            throw Api.bad("This student already has a fee for " + month + ".");
        }
        dao.add(studentId, month, amount, due);
        return Api.ok("Fee for " + month + " added.");
    }

    private Object addClassFees(Ctx ctx) throws Exception {
        int classId = Api.intParam(ctx.req, "classId", "Class");
        String month = monthText(Api.required(ctx.req, "month", "Fee month"));
        BigDecimal amount = amount(Api.required(ctx.req, "amount", "Amount"));
        LocalDate due = Api.dateParam(ctx.req, "dueDate", "Due date");

        if (DbUtil.count("SELECT COUNT(*) FROM classes WHERE class_id = ?", classId) == 0) {
            throw Api.bad("Class not found.");
        }
        int added = dao.addForClass(classId, month, amount, due);
        return Api.ok(added + " fee record(s) added for " + month
                + ". Students who already had one were skipped.");
    }
}
