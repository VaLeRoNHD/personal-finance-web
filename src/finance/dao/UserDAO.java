package finance.dao;

import finance.db.ConnectionPool;
import finance.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DAO для работы с таблицей users.
 */
public class UserDAO {

    public User findByEmail(String email) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "SELECT id, email, password_hash, full_name, created_at FROM users WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                        rs.getInt("id"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("full_name"),
                        rs.getString("created_at")
                    );
                }
            }
        } finally {
            pool.releaseConnection(conn);
        }
        return null;
    }

    public int create(Connection conn, String email, String passwordHash, String fullName) throws SQLException {
        String sql = "INSERT INTO users (email, password_hash, full_name) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, email);
            ps.setString(2, passwordHash);
            ps.setString(3, fullName);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Не удалось получить ID созданного пользователя");
    }
}