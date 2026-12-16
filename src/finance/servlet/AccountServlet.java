package finance.servlet;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import finance.dao.AccountDAO;
import finance.model.Account;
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
 * REST-сервлет для управления счетами пользователя (/api/accounts).
 */
@WebServlet("/api/accounts")
public class AccountServlet extends HttpServlet {
    private final AccountDAO accountDAO = new AccountDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            List<Account> accounts = accountDAO.findByUserId(userId);
            resp.getWriter().write(gson.toJson(accounts));
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка загрузки счетов: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            JsonObject json = JsonParser.parseReader(req.getReader()).getAsJsonObject();
            String name = getStr(json, "name").trim();
            String balanceStr = getStr(json, "balance").trim();
            String currency = getStr(json, "currency").trim();

            if (name.isEmpty()) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Введите название счёта");
                return;
            }
            BigDecimal balance = balanceStr.isEmpty() ? BigDecimal.ZERO : new BigDecimal(balanceStr);
            if (balance.compareTo(BigDecimal.ZERO) < 0) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Начальный баланс не может быть отрицательным");
                return;
            }
            if (currency.isEmpty()) {
                currency = "RUB";
            }

            accountDAO.create(userId, name, balance, currency);
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().write("{\"status\":\"created\"}");
        } catch (NumberFormatException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Некорректная сумма баланса");
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка создания счёта: " + e.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            int id = Integer.parseInt(req.getParameter("id"));
            if (accountDAO.delete(id, userId)) {
                resp.getWriter().write("{\"status\":\"deleted\"}");
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Счёт не найден");
            }
        } catch (NumberFormatException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Некорректный ID счёта");
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка удаления счёта: " + e.getMessage());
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