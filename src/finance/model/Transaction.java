package finance.model;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Модель финансовой операции (таблица transactions).
 */
public class Transaction implements Serializable {
    private int id;
    private int accountId;
    private int categoryId;
    private BigDecimal amount;
    private String type; // INCOME или EXPENSE
    private String transactionDate;
    private String comment;

    // Дополнительные поля для удобного отображения названий в интерфейсе
    private String accountName;
    private String categoryName;

    public Transaction() {
    }

    public Transaction(int id, int accountId, int categoryId, BigDecimal amount,
                       String type, String transactionDate, String comment) {
        this.id = id;
        this.accountId = accountId;
        this.categoryId = categoryId;
        this.amount = amount;
        this.type = type;
        this.transactionDate = transactionDate;
        this.comment = comment;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getAccountId() { return accountId; }
    public void setAccountId(int accountId) { this.accountId = accountId; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTransactionDate() { return transactionDate; }
    public void setTransactionDate(String transactionDate) { this.transactionDate = transactionDate; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
}