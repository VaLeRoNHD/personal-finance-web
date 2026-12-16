package finance.dao;

import finance.db.ConnectionPool;
import finance.model.Category;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с категориями доходов и расходов (таблица categories).
 */
public class CategoryDAO {

    public List<Category> findByUserId(int userId) throws SQLException {
        List<Category> list = new ArrayList<>();
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "SELECT id, user_id, name, type FROM categories WHERE user_id = ? ORDER BY type, name";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Category(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("type")
                    ));
                }
            }
        } finally {
            pool.releaseConnection(conn);
        }
        return list;
    }

    public Category findByIdAndUser(Connection conn, int categoryId, int userId) throws SQLException {
        String sql = "SELECT id, user_id, name, type FROM categories WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Category(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("type")
                    );
                }
            }
        }
        return null;
    }

    public void create(Connection conn, int userId, String name, String type) throws SQLException {
        String sql = "INSERT INTO categories (user_id, name, type) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, name);
            ps.setString(3, type);
            ps.executeUpdate();
        }
    }

    public void create(int userId, String name, String type) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try {
            create(conn, userId, name, type);
        } finally {
            pool.releaseConnection(conn);
        }
    }

    public boolean delete(int categoryId, int userId) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "DELETE FROM categories WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } finally {
            pool.releaseConnection(conn);
        }
    }
}