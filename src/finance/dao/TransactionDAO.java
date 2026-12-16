package finance.dao;

import finance.db.ConnectionPool;
import finance.model.Transaction;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с финансовыми операциями (таблица transactions).
 */
public class TransactionDAO {

    public List<Transaction> findByUserId(int userId, String fromDate, String toDate) throws SQLException {
        List<Transaction> list = new ArrayList<>();
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();

        StringBuilder sql = new StringBuilder(
            "SELECT t.id, t.account_id, t.category_id, t.amount, t.type, t.transaction_date, t.comment, " +
            "a.name AS account_name, c.name AS category_name " +
            "FROM transactions t " +
            "JOIN accounts a ON t.account_id = a.id " +
            "JOIN categories c ON t.category_id = c.id " +
            "WHERE a.user_id = ?"
        );

        if (fromDate != null && !fromDate.isEmpty()) {
            sql.append(" AND t.transaction_date >= ?");
        }
        if (toDate != null && !toDate.isEmpty()) {
            sql.append(" AND t.transaction_date <= ?");
        }
        sql.append(" ORDER BY t.transaction_date DESC, t.id DESC");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setInt(idx++, userId);
            if (fromDate != null && !fromDate.isEmpty()) {
                ps.setDate(idx++, Date.valueOf(fromDate));
            }
            if (toDate != null && !toDate.isEmpty()) {
                ps.setDate(idx++, Date.valueOf(toDate));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Transaction tx = new Transaction(
                        rs.getInt("id"),
                        rs.getInt("account_id"),
                        rs.getInt("category_id"),
                        rs.getBigDecimal("amount"),
                        rs.getString("type"),
                        rs.getString("transaction_date"),
                        rs.getString("comment")
                    );
                    tx.setAccountName(rs.getString("account_name"));
                    tx.setCategoryName(rs.getString("category_name"));
                    list.add(tx);
                }
            }
        } finally {
            pool.releaseConnection(conn);
        }
        return list;
    }

    public Transaction findByIdAndUser(Connection conn, int txId, int userId) throws SQLException {
        String sql = "SELECT t.id, t.account_id, t.category_id, t.amount, t.type, t.transaction_date, t.comment " +
                     "FROM transactions t JOIN accounts a ON t.account_id = a.id " +
                     "WHERE t.id = ? AND a.user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, txId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Transaction(
                        rs.getInt("id"),
                        rs.getInt("account_id"),
                        rs.getInt("category_id"),
                        rs.getBigDecimal("amount"),
                        rs.getString("type"),
                        rs.getString("transaction_date"),
                        rs.getString("comment")
                    );
                }
            }
        }
        return null;
    }

    public void insert(Connection conn, int accountId, int categoryId, BigDecimal amount,
                       String type, String transactionDate, String comment) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, category_id, amount, type, transaction_date, comment) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setInt(2, categoryId);
            ps.setBigDecimal(3, amount);
            ps.setString(4, type);
            ps.setDate(5, Date.valueOf(transactionDate));
            ps.setString(6, comment);
            ps.executeUpdate();
        }
    }

    public void deleteById(Connection conn, int txId) throws SQLException {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, txId);
            ps.executeUpdate();
        }
    }
}