package Backend;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Protects the three dashboards and their API endpoints
 * (every other URL, such as the login page and the assets, stays public).
 * A page request without the right role is redirected to the login page;
 * an API request gets a JSON 401/403 response.
 */
@WebFilter(urlPatterns = "/*")
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        // lower-case so that /admin.html and /Admin.html are both protected
        // (Windows file systems ignore the case of the file name)
        String path = req.getServletPath().toLowerCase();
        String required;
        if (path.equals("/admin.html") || path.startsWith("/admin/")) {
            required = "ADMIN";
        } else if (path.equals("/teacher.html") || path.startsWith("/teacher/")) {
            required = "TEACHER";
        } else if (path.equals("/student.html") || path.startsWith("/student/")) {
            required = "STUDENT";
        } else {
            chain.doFilter(request, response);   // public: login page, css, js, images
            return;
        }

        boolean page = path.endsWith(".html");

        HttpSession session = req.getSession(false);
        Object role = session == null ? null : session.getAttribute("userRole");
        boolean loggedIn = session != null && session.getAttribute("userId") != null;

        if (!loggedIn || !required.equals(role)) {
            if (page) {
                resp.sendRedirect(req.getContextPath() + "/Login.html?error=session");
            } else {
                resp.setContentType("application/json");
                resp.setCharacterEncoding("UTF-8");
                resp.setStatus(loggedIn ? 403 : 401);
                resp.getWriter().write(Api.GSON.toJson(Api.error(
                        loggedIn ? "You do not have access to this page."
                                 : "Please sign in first.")));
            }
            return;
        }

        if (page) {
            resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            resp.setHeader("Pragma", "no-cache");
            resp.setDateHeader("Expires", 0);
        }
        chain.doFilter(request, response);
    }
}
