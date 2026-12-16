package finance.service;

import finance.dao.AccountDAO;
import finance.dao.CategoryDAO;
import finance.dao.GoalDAO;
import finance.dao.TransactionDAO;
import finance.dao.UserDAO;
import finance.db.ConnectionPool;
import finance.model.Account;
import finance.model.Category;
import finance.model.Goal;
import finance.model.Transaction;
import finance.model.User;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Сервисный слой: реализация бизнес-процессов учёта личных финансов
 * с поддержкой транзакционности и пересчёта балансов.
 */
public class FinanceService {
    private final UserDAO userDAO = new UserDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final GoalDAO goalDAO = new GoalDAO();

    // Бизнес-процесс 1: Регистрация пользователя с созданием стартового счёта и категорий
    public User register(String email, String password, String fullName) throws SQLException {
        if (email == null || email.trim().isEmpty() || password == null || password.length() < 4 || fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Заполните все поля (пароль не менее 4 символов)");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (userDAO.findByEmail(cleanEmail) != null) {
            throw new IllegalArgumentException("Пользователь с таким email уже зарегистрирован");
        }

        String hash = hashPassword(password);
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try {
            conn.setAutoCommit(false);
            int userId = userDAO.create(conn, cleanEmail, hash, fullName.trim());

            // Создаём начальный счёт и базовые категории
            accountDAO.create(conn, userId, "Основная карта", BigDecimal.ZERO, "RUB");
            categoryDAO.create(conn, userId, "Зарплата / Стипендия", "INCOME");
            categoryDAO.create(conn, userId, "Подработка", "INCOME");
            categoryDAO.create(conn, userId, "Продукты", "EXPENSE");
            categoryDAO.create(conn, userId, "Транспорт", "EXPENSE");
            categoryDAO.create(conn, userId, "Развлечения", "EXPENSE");

            conn.commit();
            return new User(userId, cleanEmail, hash, fullName.trim(), null);
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
            pool.releaseConnection(conn);
        }
    }

    // Бизнес-процесс 1 (продолжение): Аутентификация пользователя
    public User login(String email, String password) throws SQLException {
        if (email == null || password == null) {
            throw new IllegalArgumentException("Введите email и пароль");
        }
        User user = userDAO.findByEmail(email.trim().toLowerCase());
        if (user == null || !user.getPasswordHash().equals(hashPassword(password))) {
            throw new IllegalArgumentException("Неверный email или пароль");
        }
        return user;
    }

    // Бизнес-процесс 4: Добавление операции с атомарным пересчётом баланса счёта
    public void addTransaction(int userId, int accountId, int categoryId, BigDecimal amount,
                               String type, String date, String comment) throws SQLException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумма операции должна быть больше нуля");
        }
        if (!"INCOME".equals(type) && !"EXPENSE".equals(type)) {
            throw new IllegalArgumentException("Некорректный тип операции");
        }

        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try {
            conn.setAutoCommit(false);

            Account account = accountDAO.findByIdAndUser(conn, accountId, userId);
            if (account == null) {
                throw new IllegalArgumentException("Счёт не найден");
            }
            Category category = categoryDAO.findByIdAndUser(conn, categoryId, userId);
            if (category == null) {
                throw new IllegalArgumentException("Категория не найдена");
            }

            BigDecimal newBalance;
            if ("INCOME".equals(type)) {
                newBalance = account.getBalance().add(amount);
            } else {
                if (account.getBalance().compareTo(amount) < 0) {
                    throw new IllegalArgumentException("Недостаточно средств на счёте «" + account.getName() + "»");
                }
                newBalance = account.getBalance().subtract(amount);
            }

            transactionDAO.insert(conn, accountId, categoryId, amount, type, date, comment);
            accountDAO.updateBalance(conn, accountId, newBalance);

            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            if (e instanceof SQLException) throw (SQLException) e;
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new SQLException(e);
        } finally {
            conn.setAutoCommit(true);
            pool.releaseConnection(conn);
        }
    }

    // Бизнес-процесс 5: Удаление ошибочной операции с откатом баланса счёта
    public void deleteTransaction(int userId, int txId) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try {
            conn.setAutoCommit(false);

            Transaction tx = transactionDAO.findByIdAndUser(conn, txId, userId);
            if (tx == null) {
                throw new IllegalArgumentException("Операция не найдена");
            }
            Account account = accountDAO.findByIdAndUser(conn, tx.getAccountId(), userId);

            BigDecimal restoredBalance;
            if ("INCOME".equals(tx.getType())) {
                if (account.getBalance().compareTo(tx.getAmount()) < 0) {
                    throw new IllegalArgumentException("Нельзя удалить доход: эти средства уже израсходованы со счёта");
                }
                restoredBalance = account.getBalance().subtract(tx.getAmount());
            } else {
                restoredBalance = account.getBalance().add(tx.getAmount());
            }

            transactionDAO.deleteById(conn, txId);
            accountDAO.updateBalance(conn, account.getId(), restoredBalance);

            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            if (e instanceof SQLException) throw (SQLException) e;
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new SQLException(e);
        } finally {
            conn.setAutoCommit(true);
            pool.releaseConnection(conn);
        }
    }

    // Бизнес-процесс 6: Пополнение финансовой цели с выбранного счёта
    public void contributeToGoal(int userId, int goalId, int accountId, BigDecimal amount) throws SQLException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумма пополнения должна быть больше нуля");
        }

        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try {
            conn.setAutoCommit(false);

            Goal goal = goalDAO.findByIdAndUser(conn, goalId, userId);
            if (goal == null) {
                throw new IllegalArgumentException("Финансовая цель не найдена");
            }
            Account account = accountDAO.findByIdAndUser(conn, accountId, userId);
            if (account == null) {
                throw new IllegalArgumentException("Счёт списания не найден");
            }
            if (account.getBalance().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Недостаточно средств на счёте «" + account.getName() + "»");
            }

            accountDAO.updateBalance(conn, accountId, account.getBalance().subtract(amount));
            goalDAO.updateCurrentAmount(conn, goalId, goal.getCurrentAmount().add(amount));

            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            if (e instanceof SQLException) throw (SQLException) e;
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new SQLException(e);
        } finally {
            conn.setAutoCommit(true);
            pool.releaseConnection(conn);
        }
    }

    // Бизнес-процесс 7: Расчёт аналитики доходов, расходов и разбивки по категориям за период
    public Map<String, Object> getPeriodStats(int userId, String fromDate, String toDate) throws SQLException {
        List<Transaction> transactions = transactionDAO.findByUserId(userId, fromDate, toDate);
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;
        Map<String, BigDecimal> expenseByCategory = new LinkedHashMap<>();

        for (Transaction tx : transactions) {
            if ("INCOME".equals(tx.getType())) {
                totalIncome = totalIncome.add(tx.getAmount());
            } else {
                totalExpense = totalExpense.add(tx.getAmount());
                String cat = tx.getCategoryName();
                BigDecimal prev = expenseByCategory.containsKey(cat) ? expenseByCategory.get(cat) : BigDecimal.ZERO;
                expenseByCategory.put(cat, prev.add(tx.getAmount()));
            }
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalIncome", totalIncome);
        stats.put("totalExpense", totalExpense);
        stats.put("netBalance", totalIncome.subtract(totalExpense));
        stats.put("expenseByCategory", expenseByCategory);
        stats.put("operationsCount", transactions.size());
        return stats;
    }

    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Алгоритм SHA-256 недоступен", e);
        }
    }
}