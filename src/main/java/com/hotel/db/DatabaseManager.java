package com.hotel.db;

import com.hotel.exception.HotelAppException;
import com.hotel.security.PasswordHasher;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.*;

public class DatabaseManager {
    private final String jdbcUrl;

    public DatabaseManager(String dbPath) {
        this.jdbcUrl = "jdbc:sqlite:" + dbPath;
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public void initialize() {
        try (Connection conn = getConnection()) {
            String sql = loadSchema();
            for (String statement : sql.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    try (Statement st = conn.createStatement()) {
                        st.execute(trimmed);
                    }
                }
            }
            seedDefaultUsers(conn);
        } catch (Exception e) {
            throw new HotelAppException("Ошибка инициализации базы данных SQLite: " + e.getMessage(), e);
        }
    }

    private void seedDefaultUsers(Connection conn) throws SQLException {
        upsertUser(conn, "admin", PasswordHasher.hash("admin123"), "ADMIN", 1);
        upsertUser(conn, "manager", PasswordHasher.hash("manager123"), "MANAGER", 2);
        upsertUser(conn, "user", PasswordHasher.hash("user123"), "USER", 3);
    }

    private void upsertUser(Connection conn, String login, String hash, String role, int guestId) throws SQLException {
        String sql = "INSERT OR IGNORE INTO Users (Login, PasswordHash, Role, GuestID) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, login);
            ps.setString(2, hash);
            ps.setString(3, role);
            ps.setInt(4, guestId);
            ps.executeUpdate();
        }
    }

    private String loadSchema() {
        try (InputStream is = getClass().getResourceAsStream("/schema.sql")) {
            if (is == null) {
                throw new HotelAppException("Не найден файл schema.sql");
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new HotelAppException("Ошибка чтения schema.sql: " + e.getMessage(), e);
        }
    }
}
