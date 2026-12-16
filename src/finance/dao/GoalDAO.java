package finance.dao;

import finance.db.ConnectionPool;
import finance.model.Goal;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с финансовыми целями / копилками (таблица goals).
 */
public class GoalDAO {

    public List<Goal> findByUserId(int userId) throws SQLException {
        List<Goal> list = new ArrayList<>();
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "SELECT id, user_id, title, target_amount, current_amount, deadline " +
                     "FROM goals WHERE user_id = ? ORDER BY id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Goal(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("title"),
                        rs.getBigDecimal("target_amount"),
                        rs.getBigDecimal("current_amount"),
                        rs.getString("deadline")
                    ));
                }
            }
        } finally {
            pool.releaseConnection(conn);
        }
        return list;
    }

    public Goal findByIdAndUser(Connection conn, int goalId, int userId) throws SQLException {
        String sql = "SELECT id, user_id, title, target_amount, current_amount, deadline " +
                     "FROM goals WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, goalId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Goal(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("title"),
                        rs.getBigDecimal("target_amount"),
                        rs.getBigDecimal("current_amount"),
                        rs.getString("deadline")
                    );
                }
            }
        }
        return null;
    }

    public void create(int userId, String title, BigDecimal targetAmount, String deadline) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "INSERT INTO goals (user_id, title, target_amount, current_amount, deadline) VALUES (?, ?, ?, 0.00, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, title);
            ps.setBigDecimal(3, targetAmount);
            if (deadline != null && !deadline.isEmpty()) {
                ps.setDate(4, Date.valueOf(deadline));
            } else {
                ps.setNull(4, Types.DATE);
            }
            ps.executeUpdate();
        } finally {
            pool.releaseConnection(conn);
        }
    }

    public void updateCurrentAmount(Connection conn, int goalId, BigDecimal newAmount) throws SQLException {
        String sql = "UPDATE goals SET current_amount = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, newAmount);
            ps.setInt(2, goalId);
            ps.executeUpdate();
        }
    }

    public boolean delete(int goalId, int userId) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "DELETE FROM goals WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, goalId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } finally {
            pool.releaseConnection(conn);
        }
    }
}