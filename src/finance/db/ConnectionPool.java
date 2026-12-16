package finance.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Потокобезопасный пул соединений JDBC для базы данных personal_finance.
 */
public class ConnectionPool {
    private static final String URL = "jdbc:mysql://localhost:3306/personal_finance";
    private static final int POOL_SIZE = 5;
    private static ConnectionPool instance;
    private final BlockingQueue<Connection> pool;

    private ConnectionPool() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("JDBC-драйвер MySQL не найден в C:\\tomcat\\lib", e);
        }

        Properties prop = createProperties();
        pool = new ArrayBlockingQueue<>(POOL_SIZE);
        for (int i = 0; i < POOL_SIZE; i++) {
            pool.add(DriverManager.getConnection(URL, prop));
        }
    }

    private Properties createProperties() {
        Properties prop = new Properties();
        prop.put("user", "root");
        prop.put("password", "");
        prop.put("characterEncoding", "UTF-8");
        prop.put("useUnicode", "true");
        return prop;
    }

    public static synchronized ConnectionPool getInstance() throws SQLException {
        if (instance == null) {
            instance = new ConnectionPool();
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        try {
            Connection conn = pool.take();
            if (conn.isClosed()) {
                conn = DriverManager.getConnection(URL, createProperties());
            }
            return conn;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Ожидание соединения из пула прервано", e);
        }
    }

    public void releaseConnection(Connection conn) {
        if (conn != null) {
            pool.offer(conn);
        }
    }
}