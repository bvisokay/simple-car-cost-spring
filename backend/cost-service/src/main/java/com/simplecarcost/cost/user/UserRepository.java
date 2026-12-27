package com.simplecarcost.cost.user;

import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {
    private final JdbcClient db;

    UserRepository(JdbcClient db) {
        this.db = db;
    }

    UUID insert(String username, String email, String passwordHash) {
        return db.sql("""
                INSERT INTO users (username, email, password_hash, annual_miles, useful_miles)
                VALUES (:username, :email, :hash, :annual, :useful) RETURNING id""")
                .param("username", username)
                .param("email", email)
                .param("hash", passwordHash)
                .param("annual", Settings.DEFAULT.annualMiles())
                .param("useful", Settings.DEFAULT.usefulMiles())
                .query(UUID.class).single();
    }

    Optional<User> findByUsername(String username) {
        return db.sql("SELECT id, username, password_hash FROM users WHERE username = ?")
                .param(username).query(User.class).optional();
    }

    Optional<User> findById(UUID id) {
        return db.sql("SELECT id, username, password_hash FROM users WHERE id = ?")
                .param(id).query(User.class).optional();
    }

    boolean usernameExists(String username) {
        return db.sql("SELECT EXISTS (SELECT 1 FROM users WHERE username = ?)")
                .param(username).query(Boolean.class).single();
    }

    boolean emailExists(String email) {
        return db.sql("SELECT EXISTS (SELECT 1 FROM users WHERE email = ?)")
                .param(email).query(Boolean.class).single();
    }

    void updatePassword(UUID id, String passwordHash) {
        db.sql("UPDATE users SET password_hash = ? WHERE id = ?").param(passwordHash).param(id).update();
    }

    public Optional<Settings> findSettings(UUID id) {
        return db.sql("SELECT annual_miles, useful_miles FROM users WHERE id = ?")
                .param(id).query(Settings.class).optional();
    }

    void updateSettings(UUID id, Settings settings) {
        db.sql("UPDATE users SET annual_miles = ?, useful_miles = ? WHERE id = ?")
                .param(settings.annualMiles()).param(settings.usefulMiles()).param(id).update();
    }
}
