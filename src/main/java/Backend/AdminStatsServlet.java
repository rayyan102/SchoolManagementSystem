package Backend;

import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/** Admin: dashboard numbers and the logged-in admin's name. */
@WebServlet("/admin/stats")
public class AdminStatsServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected String role() {
        return "ADMIN";
    }

    @Override
    protected Object handle(Ctx ctx, String action) throws Exception {
        switch (action) {
            case "getStats":
                return new StatsDao().dashboard();
            case "me":
                Map<String, Object> me = DbUtil.one(
                    "SELECT a.admin_id AS id, a.full_name AS name, u.email "
                  + "FROM admin a JOIN users u ON u.user_id = a.user_id "
                  + "WHERE a.user_id = ?", ctx.userId);
                if (me == null) {
                    throw new Api.ApiException(403, "Admin profile not found.");
                }
                return me;
            default:
                throw Api.bad("Invalid action.");
        }
    }
}
