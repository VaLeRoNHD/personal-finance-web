package finance.dao;

import finance.db.ConnectionPool;
import finance.model.Account;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы со счетами пользователя (таблица accounts).
 */
public class AccountDAO {

    public List<Account> findByUserId(int userId) throws SQLException {
        List<Account> list = new ArrayList<>();
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "SELECT id, user_id, name, balance, currency FROM accounts WHERE user_id = ? ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Account(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getBigDecimal("balance"),
                        rs.getString("currency")
                    ));
                }
            }
        } finally {
            pool.releaseConnection(conn);
        }
        return list;
    }

    public Account findByIdAndUser(Connection conn, int accountId, int userId) throws SQLException {
        String sql = "SELECT id, user_id, name, balance, currency FROM accounts WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Account(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getBigDecimal("balance"),
                        rs.getString("currency")
                    );
                }
            }
        }
        return null;
    }

    public void create(Connection conn, int userId, String name, BigDecimal balance, String currency) throws SQLException {
        String sql = "INSERT INTO accounts (user_id, name, balance, currency) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, name);
            ps.setBigDecimal(3, balance);
            ps.setString(4, currency);
            ps.executeUpdate();
        }
    }

    public void create(int userId, String name, BigDecimal balance, String currency) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try {
            create(conn, userId, name, balance, currency);
        } finally {
            pool.releaseConnection(conn);
        }
    }

    public void updateBalance(Connection conn, int accountId, BigDecimal newBalance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, newBalance);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }

    public boolean delete(int accountId, int userId) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        String sql = "DELETE FROM accounts WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } finally {
            pool.releaseConnection(conn);
        }
    }
}