package finance.servlet;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import finance.dao.TransactionDAO;
import finance.model.Transaction;
import finance.service.FinanceService;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * REST-сервлет для добавления, просмотра и удаления транзакций (/api/transactions).
 */
@WebServlet("/api/transactions")
public class TransactionServlet extends HttpServlet {
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final FinanceService financeService = new FinanceService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        String from = req.getParameter("from");
        String to = req.getParameter("to");
        try {
            List<Transaction> list = transactionDAO.findByUserId(userId, from, to);
            resp.getWriter().write(gson.toJson(list));
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка загрузки операций: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            JsonObject json = JsonParser.parseReader(req.getReader()).getAsJsonObject();
            int accountId = Integer.parseInt(getStr(json, "accountId"));
            int categoryId = Integer.parseInt(getStr(json, "categoryId"));
            BigDecimal amount = new BigDecimal(getStr(json, "amount").trim());
            String type = getStr(json, "type").trim();
            String date = getStr(json, "transactionDate").trim();
            String comment = getStr(json, "comment").trim();

            if (date.isEmpty()) {
                date = LocalDate.now().toString();
            }

            financeService.addTransaction(userId, accountId, categoryId, amount, type, date, comment);
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().write("{\"status\":\"created\"}");
        } catch (IllegalArgumentException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка сохранения операции: " + e.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            int txId = Integer.parseInt(req.getParameter("id"));
            financeService.deleteTransaction(userId, txId);
            resp.getWriter().write("{\"status\":\"deleted\"}");
        } catch (IllegalArgumentException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка удаления операции: " + e.getMessage());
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