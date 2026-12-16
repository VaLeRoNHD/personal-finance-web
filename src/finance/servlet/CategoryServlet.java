package finance.servlet;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import finance.dao.CategoryDAO;
import finance.model.Category;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * REST-сервлет для управления категориями доходов и расходов (/api/categories).
 */
@WebServlet("/api/categories")
public class CategoryServlet extends HttpServlet {
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            List<Category> categories = categoryDAO.findByUserId(userId);
            resp.getWriter().write(gson.toJson(categories));
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка загрузки категорий: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            JsonObject json = JsonParser.parseReader(req.getReader()).getAsJsonObject();
            String name = getStr(json, "name").trim();
            String type = getStr(json, "type").trim();

            if (name.isEmpty()) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Введите название категории");
                return;
            }
            if (!"INCOME".equals(type) && !"EXPENSE".equals(type)) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Выберите тип категории (доход или расход)");
                return;
            }

            categoryDAO.create(userId, name, type);
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().write("{\"status\":\"created\"}");
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка создания категории: " + e.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = (Integer) req.getSession().getAttribute("userId");
        try {
            int id = Integer.parseInt(req.getParameter("id"));
            if (categoryDAO.delete(id, userId)) {
                resp.getWriter().write("{\"status\":\"deleted\"}");
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Категория не найдена");
            }
        } catch (NumberFormatException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Некорректный ID категории");
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка удаления категории: " + e.getMessage());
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