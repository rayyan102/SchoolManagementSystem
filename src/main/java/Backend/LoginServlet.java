
package Backend;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        // Empty fields validation
        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {

            response.sendRedirect(
                request.getContextPath() + "/Login.html?error=empty"
            );
            return;
        }

        email = email.trim().toLowerCase();

        // Calling UserDAO
        UserDAO userDAO = new UserDAO();
        User user = userDAO.login(email, password);

        // Invalid login
        if (user == null) {
            response.sendRedirect(
                request.getContextPath() + "/Login.html?error=invalid"
            );
            return;
        }

        // Creating session
        HttpSession session = request.getSession();
        session.setAttribute("userId", user.getUserId());
        session.setAttribute("email", user.getEmail());
        session.setAttribute("userRole", user.getUserRole());

        // Role-based dashboard routing
        String role = user.getUserRole();

        if ("ADMIN".equalsIgnoreCase(role)) {
            response.sendRedirect(
                request.getContextPath() + "/Admin.html"
            );

        } else if ("TEACHER".equalsIgnoreCase(role)) {
            response.sendRedirect(
                request.getContextPath() + "/Teacher.html"
            );

        } else if ("STUDENT".equalsIgnoreCase(role)) {
            response.sendRedirect(
                request.getContextPath() + "/Student.html"
            );

        } else {
            session.invalidate();

            response.sendRedirect(
                request.getContextPath() + "/Login.html?error=invalid"
            );
        }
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
