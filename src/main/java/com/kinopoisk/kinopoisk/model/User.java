// User.java
package com.kinopoisk.kinopoisk.model;

import java.time.LocalDateTime;

public class User {
    private Integer id;
    private String login;
    private String password;
    private String email;
    private String role; // "USER" или "ADMIN"
    private Boolean hasSubscription; // Есть ли подписка
    private LocalDateTime subscriptionEnd; // Дата окончания подписки
    private LocalDateTime subscriptionStart; // ДОБАВЛЕНО: Дата начала подписки

    public User() {}

    // Геттеры и сеттеры
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Boolean getHasSubscription() {
        return hasSubscription;
    }

    public void setHasSubscription(Boolean hasSubscription) {
        this.hasSubscription = hasSubscription;
    }

    public LocalDateTime getSubscriptionEnd() {
        return subscriptionEnd;
    }

    public void setSubscriptionEnd(LocalDateTime subscriptionEnd) {
        this.subscriptionEnd = subscriptionEnd;
    }

    // ДОБАВЛЕНО: геттер и сеттер для subscriptionStart
    public LocalDateTime getSubscriptionStart() {
        return subscriptionStart;
    }

    public void setSubscriptionStart(LocalDateTime subscriptionStart) {
        this.subscriptionStart = subscriptionStart;
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    // ДОБАВЛЕНО: проверка активной подписки
    public boolean isSubscriptionActive() {
        return hasSubscription != null && hasSubscription &&
                subscriptionEnd != null && subscriptionEnd.isAfter(LocalDateTime.now());
    }

    // ДОБАВЛЕНО: оставшееся время подписки
    public String getSubscriptionRemainingTime() {
        if (!isSubscriptionActive()) {
            return "Неактивна";
        }

        long days = java.time.Duration.between(LocalDateTime.now(), subscriptionEnd).toDays();
        if (days > 0) {
            return days + " дней";
        } else {
            return "Менее дня";
        }
    }
}