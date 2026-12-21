package Backend;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final int SESSION_SECONDS = 60 * 60;

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            redirect(request, response, "error=empty");
            return;
        }

        email = email.trim().toLowerCase();

        UserDAO userDAO = new UserDAO();
        User user = userDAO.login(email, password);

        if (user == null) {
            // the DAO returns null for a wrong password and for a database
            // failure, so check the database to show the right message
            redirect(request, response,
                    databaseAvailable() ? "error=invalid" : "error=server");
            return;
        }

        String role = user.getUserRole();
        int profileId;

        try {
            profileId = profileId(user.getUserId(), role);
        } catch (SQLException e) {
            System.out.println("Login profile lookup failed: " + e.getMessage());
            redirect(request, response, "error=server");
            return;
        }

        if (profileId == -1) {
            redirect(request, response, "error=invalid");
            return;
        }
        if (profileId == -2) {
            redirect(request, response, "error=inactive");
            return;
        }

        // new session id on every login (prevents session fixation)
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(SESSION_SECONDS);

        session.setAttribute("userId", user.getUserId());
        session.setAttribute("email", user.getEmail());
        session.setAttribute("userRole", role);
        session.setAttribute("profileId", profileId);

        if ("ADMIN".equalsIgnoreCase(role)) {
            response.sendRedirect(request.getContextPath() + "/Admin.html");
        } else if ("TEACHER".equalsIgnoreCase(role)) {
            response.sendRedirect(request.getContextPath() + "/Teacher.html");
        } else {
            response.sendRedirect(request.getContextPath() + "/Student.html");
        }
    }

    /** admin_id / teacher_id / student_id, -1 = no profile, -2 = inactive teacher. */
    private int profileId(int userId, String role) throws SQLException {
        Map<String, Object> row;

        if ("ADMIN".equalsIgnoreCase(role)) {
            row = DbUtil.one("SELECT admin_id AS id FROM admin WHERE user_id = ?", userId);
        } else if ("TEACHER".equalsIgnoreCase(role)) {
            row = DbUtil.one("SELECT teacher_id AS id, status FROM teacher "
                           + "WHERE user_id = ?", userId);
            if (row != null && !"ACTIVE".equals(row.get("status"))) {
                return -2;
            }
        } else if ("STUDENT".equalsIgnoreCase(role)) {
            row = DbUtil.one("SELECT student_id AS id FROM student WHERE user_id = ?", userId);
        } else {
            return -1;
        }

        return row == null ? -1 : ((Number) row.get("id")).intValue();
    }

    private boolean databaseAvailable() {
        try {
            DbUtil.count("SELECT 1 FROM dual");
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private void redirect(HttpServletRequest request, HttpServletResponse response,
                          String query) throws IOException {
        response.sendRedirect(request.getContextPath() + "/Login.html?" + query);
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.sendRedirect(
            request.getContextPath() + "/Login.html"
        );
    }
}
