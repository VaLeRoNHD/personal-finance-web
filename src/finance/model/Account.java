package finance.model;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Модель счёта или кошелька пользователя (таблица accounts).
 */
public class Account implements Serializable {
    private int id;
    private int userId;
    private String name;
    private BigDecimal balance;
    private String currency;

    public Account() {
    }

    public Account(int id, int userId, String name, BigDecimal balance, String currency) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.balance = balance;
        this.currency = currency;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
}