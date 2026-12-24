package com.hotel.service;

import com.hotel.db.DatabaseManager;
import com.hotel.exception.HotelAppException;
import com.hotel.model.User;
import com.hotel.security.PasswordHasher;

import java.sql.*;

public class AuthService {
    private final DatabaseManager db;

    public AuthService(DatabaseManager db) {
        this.db = db;
    }

    public User login(String login, String password) {
        if (login == null || login.isBlank() || password == null || password.isBlank()) {
            throw new HotelAppException("Введите логин и пароль.");
        }
        String sql = "SELECT ID, Login, Role, GuestID FROM Users WHERE Login = ? AND PasswordHash = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, login.trim());
            ps.setString(2, PasswordHasher.hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new HotelAppException("Неверный логин или пароль.");
                }
                int guestIdVal = rs.getInt("GuestID");
                Integer guestId = rs.wasNull() ? null : guestIdVal;
                return new User(rs.getInt("ID"), rs.getString("Login"), rs.getString("Role"), guestId);
            }
        } catch (HotelAppException e) {
            throw e;
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка подключения к БД при авторизации: " + e.getMessage(), e);
        }
    }

    public User register(String login, String password, String fullName, String passportNum, String email, String phone) {
        if (login == null || login.isBlank() || password == null || password.length() < 4) {
            throw new HotelAppException("Логин обязателен, пароль должен быть не короче 4 символов.");
        }
        if (fullName == null || fullName.isBlank() || passportNum == null || passportNum.isBlank() || email == null || email.isBlank()) {
            throw new HotelAppException("Заполните ФИО, паспортные данные и email.");
        }

        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long guestId;
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO Guest (FullName, PassportNum, Email) VALUES (?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, fullName.trim());
                    ps.setString(2, passportNum.trim());
                    ps.setString(3, email.trim());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new HotelAppException("Не удалось создать профиль гостя.");
                        }
                        guestId = keys.getLong(1);
                    }
                }

                if (phone != null && !phone.isBlank()) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO GuestPhone (GuestID, PhoneID) VALUES (?, ?)")) {
                        ps.setLong(1, guestId);
                        ps.setString(2, phone.trim());
                        ps.executeUpdate();
                    }
                }

                long userId;
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO Users (Login, PasswordHash, Role, GuestID) VALUES (?, ?, 'USER', ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, login.trim());
                    ps.setString(2, PasswordHasher.hash(password));
                    ps.setLong(3, guestId);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new HotelAppException("Не удалось создать учётную запись.");
                        }
                        userId = keys.getLong(1);
                    }
                }

                conn.commit();
                return new User((int) userId, login.trim(), "USER", (int) guestId);
            } catch (SQLException e) {
                conn.rollback();
                throw new HotelAppException("Пользователь с таким логином, паспортом или email уже существует.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (HotelAppException e) {
            throw e;
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка регистрации: " + e.getMessage(), e);
        }
    }
}
