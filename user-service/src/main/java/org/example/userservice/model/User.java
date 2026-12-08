package org.example.userservice.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String role = "user";

    @Column(name = "default_currency_id")
    private Long defaultCurrencyId;

    public User() {}

    public User(String name, String username, String passwordHash, String role, Long defaultCurrencyId) {
        this.name = name;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.defaultCurrencyId = defaultCurrencyId;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Long getDefaultCurrencyId() { return defaultCurrencyId; }
    public void setDefaultCurrencyId(Long defaultCurrencyId) { this.defaultCurrencyId = defaultCurrencyId; }
}
