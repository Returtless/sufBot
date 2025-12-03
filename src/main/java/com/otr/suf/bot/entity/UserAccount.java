package com.otr.suf.bot.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/**
 * Пользователь системы (не обязательно Telegram-пользователь 1:1).
 * Позже можно связать с Telegram-id, LDAP и т.п.
 */
@Entity
@Table(name = "users")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    /**
     * Хэш пароля (конкретный алгоритм и хранение настроим позже).
     */
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    /**
     * Простое хранение ролей в виде строки (например, "ROLE_ADMIN,ROLE_USER").
     * При необходимости вынесем в отдельную таблицу.
     */
    @Column
    private String roles;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRoles() {
        return roles;
    }

    public void setRoles(String roles) {
        this.roles = roles;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}


