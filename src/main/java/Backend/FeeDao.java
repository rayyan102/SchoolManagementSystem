package Backend;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Student fees (table fee). */
public class FeeDao {

    public List<Map<String, Object>> list(int studentId, int classId,
                                          String status, String month)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT f.fee_id, f.student_id, s.full_name AS student_name, "
              + "c.class_name, f.fee_month, f.amount, f.due_date, f.pay_date, "
              + "f.status, "
              + "CASE WHEN f.status = 'UNPAID' AND f.due_date < TRUNC(SYSDATE) "
              + "THEN 1 ELSE 0 END AS overdue "
              + "FROM fee f JOIN student s ON s.student_id = f.student_id "
              + "JOIN classes c ON c.class_id = s.class_id WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (studentId > 0) {
            sql.append("AND f.student_id = ? ");
            params.add(studentId);
        }
        if (classId > 0) {
            sql.append("AND s.class_id = ? ");
            params.add(classId);
        }
        if (status != null) {
            sql.append("AND f.status = ? ");
            params.add(status);
        }
        if (month != null) {
            sql.append("AND f.fee_month = ? ");
            params.add(month);
        }
        sql.append("ORDER BY f.due_date DESC, f.fee_id DESC");
        return DbUtil.query(sql.toString(), params.toArray());
    }

    public boolean exists(int studentId, String month) throws SQLException {
        return DbUtil.count("SELECT COUNT(*) FROM fee WHERE student_id = ? "
                + "AND fee_month = ?", studentId, month) > 0;
    }

    public boolean add(int studentId, String month, BigDecimal amount,
                       LocalDate dueDate) throws SQLException {
        return DbUtil.update(
                "INSERT INTO fee (student_id, fee_month, amount, due_date) "
              + "VALUES (?, ?, ?, ?)", studentId, month, amount, dueDate) > 0;
    }

    /** Adds the fee for every student of the class that has none for the month. */
    public int addForClass(int classId, String month, BigDecimal amount,
                           LocalDate dueDate) throws SQLException {
        return DbUtil.update(
                "INSERT INTO fee (student_id, fee_month, amount, due_date) "
              + "SELECT s.student_id, ?, ?, ? FROM student s "
              + "WHERE s.class_id = ? AND NOT EXISTS (SELECT 1 FROM fee f "
              + "WHERE f.student_id = s.student_id AND f.fee_month = ?)",
                month, amount, dueDate, classId, month);
    }

    public boolean markPaid(int feeId, LocalDate payDate) throws SQLException {
        return DbUtil.update(
                "UPDATE fee SET status = 'PAID', pay_date = ? "
              + "WHERE fee_id = ? AND status = 'UNPAID'", payDate, feeId) > 0;
    }

    public boolean markUnpaid(int feeId) throws SQLException {
        return DbUtil.update(
                "UPDATE fee SET status = 'UNPAID', pay_date = NULL "
              + "WHERE fee_id = ? AND status = 'PAID'", feeId) > 0;
    }

    public boolean deleteUnpaid(int feeId) throws SQLException {
        return DbUtil.update(
                "DELETE FROM fee WHERE fee_id = ? AND status = 'UNPAID'", feeId) > 0;
    }

    public Map<String, Object> summary() throws SQLException {
        return DbUtil.one(
                "SELECT NVL(SUM(CASE WHEN status = 'PAID' THEN amount END), 0) AS paid_amount, "
              + "NVL(SUM(CASE WHEN status = 'UNPAID' THEN amount END), 0) AS unpaid_amount, "
              + "COUNT(CASE WHEN status = 'PAID' THEN 1 END) AS paid_count, "
              + "COUNT(CASE WHEN status = 'UNPAID' THEN 1 END) AS unpaid_count, "
              + "COUNT(CASE WHEN status = 'UNPAID' AND due_date < TRUNC(SYSDATE) "
              + "THEN 1 END) AS overdue_count FROM fee");
    }
}
