package finance.servlet;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import finance.dao.GoalDAO;
import finance.model.Goal;
import finance.service.FinanceService;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * REST-сервлет для управления финансовыми целями / копилками (/api/goals).
 */
@WebServlet("/api/goals")
public class GoalServlet extends HttpServlet {
    private final GoalDAO goalDAO = new GoalDAO();
    private final FinanceService financeService = new FinanceService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            List<Goal> goals = goalDAO.findByUserId(userId);
            resp.getWriter().write(gson.toJson(goals));
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка загрузки целей: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            JsonObject json = JsonParser.parseReader(req.getReader()).getAsJsonObject();
            String action = getStr(json, "action");

            if ("contribute".equals(action)) {
                int goalId = Integer.parseInt(getStr(json, "goalId"));
                int accountId = Integer.parseInt(getStr(json, "accountId"));
                BigDecimal amount = new BigDecimal(getStr(json, "amount").trim());
                financeService.contributeToGoal(userId, goalId, accountId, amount);
                resp.getWriter().write("{\"status\":\"contributed\"}");
                return;
            }

            String title = getStr(json, "title").trim();
            BigDecimal targetAmount = new BigDecimal(getStr(json, "targetAmount").trim());
            String deadline = getStr(json, "deadline").trim();

            if (title.isEmpty()) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Введите название цели");
                return;
            }
            if (targetAmount.compareTo(BigDecimal.ZERO) <= 0) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Целевая сумма должна быть больше нуля");
                return;
            }

            goalDAO.create(userId, title, targetAmount, deadline);
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().write("{\"status\":\"created\"}");
        } catch (IllegalArgumentException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка работы с целью: " + e.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            int goalId = Integer.parseInt(req.getParameter("id"));
            if (goalDAO.delete(goalId, userId)) {
                resp.getWriter().write("{\"status\":\"deleted\"}");
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Цель не найдена");
            }
        } catch (NumberFormatException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Некорректный ID цели");
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка удаления цели: " + e.getMessage());
        }
    }

    private String getStr(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : "";
    }

    private void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        Map<String, String> err = new LinkedHashMap<>();
        err.put("error", message);
        resp.getWriter().write(gson.toJson(err));
    }
}