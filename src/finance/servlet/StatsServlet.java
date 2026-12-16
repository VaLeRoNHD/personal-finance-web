package finance.servlet;

import com.google.gson.Gson;
import finance.service.FinanceService;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * REST-сервлет для формирования финансовой статистики за период (/api/stats).
 */
@WebServlet("/api/stats")
public class StatsServlet extends HttpServlet {
    private final FinanceService financeService = new FinanceService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        String from = req.getParameter("from");
        String to = req.getParameter("to");
        try {
            Map<String, Object> stats = financeService.getPeriodStats(userId, from, to);
            resp.getWriter().write(gson.toJson(stats));
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            Map<String, String> err = new LinkedHashMap<>();
            err.put("error", "Ошибка расчёта статистики: " + e.getMessage());
            resp.getWriter().write(gson.toJson(err));
        }
    }
}