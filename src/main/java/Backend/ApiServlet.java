package Backend;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Base class for all JSON endpoints.
 * Checks the session and the required role on every request, converts
 * exceptions into JSON errors, and resolves the logged-in user's profile id
 * on the server (ids are never taken from request parameters).
 */
public abstract class ApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** ADMIN, TEACHER or STUDENT. */
    protected abstract String role();

    /** Returns the object that is written as JSON. */
    protected abstract Object handle(Ctx ctx, String action) throws Exception;

    public static final class Ctx {
        public final HttpServletRequest req;
        public final int userId;
        private final String role;
        private Integer profile;

        Ctx(HttpServletRequest req, int userId, String role) {
            this.req = req;
            this.userId = userId;
            this.role = role;
        }

        public boolean isPost() {
            return "POST".equals(req.getMethod());
        }

        public void requirePost() {
            if (!isPost()) {
                throw new Api.ApiException(405, "This action requires POST.");
            }
        }

        /** admin_id, teacher_id or student_id of the logged-in user. */
        public int profileId() throws SQLException {
            if (profile != null) {
                return profile;
            }
            String sql;
            switch (role) {
                case "ADMIN":
                    sql = "SELECT admin_id AS id FROM admin WHERE user_id = ?";
                    break;
                case "TEACHER":
                    sql = "SELECT teacher_id AS id FROM teacher "
                        + "WHERE user_id = ? AND status = 'ACTIVE'";
                    break;
                default:
                    sql = "SELECT student_id AS id FROM student WHERE user_id = ?";
            }
            Map<String, Object> row = DbUtil.one(sql, userId);
            if (row == null) {
                throw new Api.ApiException(403,
                        "Your account has no active profile.");
            }
            profile = ((Number) row.get("id")).intValue();
            return profile;
        }

        public String param(String name) {
            return Api.str(req, name);
        }
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json");
        resp.setHeader("Cache-Control", "no-store");

        String method = req.getMethod();
        if (!"GET".equals(method) && !"POST".equals(method)) {
            Api.write(resp, 405, Api.error("Method not allowed."));
            return;
        }

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            Api.write(resp, 401, Api.error("Please sign in first."));
            return;
        }
        if (!role().equals(session.getAttribute("userRole"))) {
            Api.write(resp, 403, Api.error("You do not have access to this page."));
            return;
        }

        int userId = (Integer) session.getAttribute("userId");
        Ctx ctx = new Ctx(req, userId, role());

        try {
            String action = Api.str(req, "action");
            if (action == null) {
                throw Api.bad("Invalid action.");
            }
            Object result = handle(ctx, action);
            Api.write(resp, 200, result == null ? Api.ok("Done.") : result);
        } catch (Api.ApiException e) {
            Api.write(resp, e.status, Api.error(e.getMessage()));
        } catch (SQLException e) {
            System.out.println("SQL error in " + getClass().getSimpleName()
                    + ": " + e.getMessage());
            int status = e.getErrorCode() == 1 || e.getErrorCode() == 2292
                    ? 400 : 500;
            Api.write(resp, status, Api.error(Api.friendly(e)));
        } catch (Exception e) {
            e.printStackTrace();
            Api.write(resp, 500, Api.error("Unexpected server error."));
        }
    }
}
