package finance.model;

import java.io.Serializable;

/**
 * Модель пользователя системы (таблица users).
 */
public class User implements Serializable {
    private int id;
    private String email;
    private String passwordHash;
    private String fullName;
    private String createdAt;

    public User() {
    }

    public User(int id, String email, String passwordHash, String fullName, String createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}