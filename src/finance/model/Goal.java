package finance.model;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Модель финансовой цели / копилки (таблица goals).
 */
public class Goal implements Serializable {
    private int id;
    private int userId;
    private String title;
    private BigDecimal targetAmount;
    private BigDecimal currentAmount;
    private String deadline;

    public Goal() {
    }

    public Goal(int id, int userId, String title, BigDecimal targetAmount,
                BigDecimal currentAmount, String deadline) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.targetAmount = targetAmount;
        this.currentAmount = currentAmount;
        this.deadline = deadline;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public BigDecimal getTargetAmount() { return targetAmount; }
    public void setTargetAmount(BigDecimal targetAmount) { this.targetAmount = targetAmount; }

    public BigDecimal getCurrentAmount() { return currentAmount; }
    public void setCurrentAmount(BigDecimal currentAmount) { this.currentAmount = currentAmount; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
}