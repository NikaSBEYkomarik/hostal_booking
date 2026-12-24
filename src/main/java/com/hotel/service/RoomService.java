package com.hotel.service;

import com.hotel.db.DatabaseManager;
import com.hotel.exception.HotelAppException;
import com.hotel.model.RoomItem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoomService {
    private final DatabaseManager db;

    public RoomService(DatabaseManager db) {
        this.db = db;
    }

    public List<RoomItem> searchRooms(String searchQuery, String categoryFilter, boolean onlyAvailable, String sortBy) {
        StringBuilder sql = new StringBuilder(
            "SELECT r.ID, r.HotelID, h.Name AS HotelName, r.RoomCategoryID, rc.Name AS CategoryName, " +
            "r.Floor, r.PricePerNight, r.IsAvailable " +
            "FROM Room r " +
            "JOIN Hotel h ON r.HotelID = h.ID " +
            "JOIN RoomCategory rc ON r.RoomCategoryID = rc.ID " +
            "WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        if (searchQuery != null && !searchQuery.isBlank()) {
            sql.append("AND (LOWER(h.Name) LIKE ? OR LOWER(rc.Name) LIKE ? OR CAST(r.ID AS TEXT) LIKE ?) ");
            String q = "%" + searchQuery.trim().toLowerCase() + "%";
            params.add(q);
            params.add(q);
            params.add(q);
        }
        if (categoryFilter != null && !categoryFilter.isBlank() && !"Все".equalsIgnoreCase(categoryFilter)) {
            sql.append("AND rc.Name = ? ");
            params.add(categoryFilter);
        }
        if (onlyAvailable) {
            sql.append("AND r.IsAvailable = 1 ");
        }

        String orderClause = switch (sortBy == null ? "" : sortBy) {
            case "Цена ↑" -> "ORDER BY r.PricePerNight ASC";
            case "Цена ↓" -> "ORDER BY r.PricePerNight DESC";
            case "Этаж ↑" -> "ORDER BY r.Floor ASC";
            case "Категория" -> "ORDER BY rc.Name ASC, r.PricePerNight ASC";
            default -> "ORDER BY r.ID ASC";
        };
        sql.append(orderClause);

        List<RoomItem> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new RoomItem(
                        rs.getInt("ID"),
                        rs.getInt("HotelID"),
                        rs.getString("HotelName"),
                        rs.getInt("RoomCategoryID"),
                        rs.getString("CategoryName"),
                        rs.getInt("Floor"),
                        rs.getDouble("PricePerNight"),
                        rs.getInt("IsAvailable") == 1
                    ));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка получения списка номеров: " + e.getMessage(), e);
        }
    }

    public int addRoom(int hotelId, int categoryId, int floor, double pricePerNight, boolean available) {
        if (floor <= 0 || pricePerNight <= 0) {
            throw new HotelAppException("Этаж и цена за ночь должны быть положительными числами.");
        }
        String sql = "INSERT INTO Room (HotelID, RoomCategoryID, Floor, PricePerNight, IsAvailable) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, hotelId);
            ps.setInt(2, categoryId);
            ps.setInt(3, floor);
            ps.setDouble(4, pricePerNight);
            ps.setInt(5, available ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка добавления номера: " + e.getMessage(), e);
        }
    }

    public void updateRoom(int roomId, int categoryId, int floor, double pricePerNight, boolean available) {
        if (floor <= 0 || pricePerNight <= 0) {
            throw new HotelAppException("Этаж и цена за ночь должны быть положительными.");
        }
        String sql = "UPDATE Room SET RoomCategoryID = ?, Floor = ?, PricePerNight = ?, IsAvailable = ? WHERE ID = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, floor);
            ps.setDouble(3, pricePerNight);
            ps.setInt(4, available ? 1 : 0);
            ps.setInt(5, roomId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new HotelAppException("Номер с ID=" + roomId + " не найден.");
            }
        } catch (HotelAppException e) {
            throw e;
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка обновления номера: " + e.getMessage(), e);
        }
    }
}
