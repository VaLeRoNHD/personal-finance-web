package finance.servlet;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import finance.model.User;
import finance.service.FinanceService;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * REST-сервлет аутентификации и регистрации (/api/auth).
 */
@WebServlet("/api/auth")
public class AuthServlet extends HttpServlet {
    private final FinanceService financeService = new FinanceService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        Map<String, Object> result = new LinkedHashMap<>();
        if (session != null && session.getAttribute("userId") != null) {
            result.put("authenticated", true);
            result.put("userId", session.getAttribute("userId"));
            result.put("fullName", session.getAttribute("fullName"));
            result.put("email", session.getAttribute("email"));
            resp.getWriter().write(gson.toJson(result));
        } else {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            result.put("authenticated", false);
            resp.getWriter().write(gson.toJson(result));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            JsonObject json = JsonParser.parseReader(req.getReader()).getAsJsonObject();
            String action = getStr(json, "action");

            if ("logout".equals(action)) {
                HttpSession session = req.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                resp.getWriter().write("{\"status\":\"logged_out\"}");
                return;
            }

            User user;
            if ("register".equals(action)) {
                user = financeService.register(
                    getStr(json, "email"),
                    getStr(json, "password"),
                    getStr(json, "fullName")
                );
                resp.setStatus(HttpServletResponse.SC_CREATED);
            } else if ("login".equals(action)) {
                user = financeService.login(
                    getStr(json, "email"),
                    getStr(json, "password")
                );
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"error\":\"Неизвестное действие\"}");
                return;
            }

            HttpSession session = req.getSession(true);
            session.setAttribute("userId", user.getId());
            session.setAttribute("fullName", user.getFullName());
            session.setAttribute("email", user.getEmail());

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("status", "ok");
            result.put("userId", user.getId());
            result.put("fullName", user.getFullName());
            result.put("email", user.getEmail());
            resp.getWriter().write(gson.toJson(result));
        } catch (IllegalArgumentException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Ошибка БД: " + e.getMessage());
        } catch (Exception e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Некорректный формат запроса");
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