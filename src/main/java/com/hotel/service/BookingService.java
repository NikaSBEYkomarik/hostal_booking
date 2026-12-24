package com.hotel.service;

import com.hotel.db.DatabaseManager;
import com.hotel.exception.HotelAppException;
import com.hotel.model.BookingSummary;
import com.hotel.model.RoomItem;

import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class BookingService {
    private final DatabaseManager db;

    public BookingService(DatabaseManager db) {
        this.db = db;
    }

    public int checkout(int guestId, List<RoomItem> cartItems, String dateIn, String dateOut, int paymentMethodId) {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new HotelAppException("Корзина пуста. Добавьте хотя бы один номер.");
        }
        LocalDate in = LocalDate.parse(dateIn);
        LocalDate out = LocalDate.parse(dateOut);
        long nights = ChronoUnit.DAYS.between(in, out);
        if (nights <= 0) {
            throw new HotelAppException("Дата выезда должна быть позже даты заезда.");
        }

        double total = cartItems.stream().mapToDouble(RoomItem::pricePerNight).sum() * nights;

        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (RoomItem room : cartItems) {
                    try (PreparedStatement check = conn.prepareStatement("SELECT IsAvailable FROM Room WHERE ID = ?")) {
                        check.setInt(1, room.id());
                        try (ResultSet rs = check.executeQuery()) {
                            if (!rs.next() || rs.getInt("IsAvailable") == 0) {
                                throw new HotelAppException("Номер #" + room.id() + " больше не доступен.");
                            }
                        }
                    }
                }

                long bookingId;
                String insertBooking =
                    "INSERT INTO Booking (GuestID, DateIn, DateOut, PaymentMethodID, StatusID, TotalPrice) " +
                    "VALUES (?, ?, ?, ?, 2, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertBooking, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, guestId);
                    ps.setString(2, in.toString());
                    ps.setString(3, out.toString());
                    ps.setInt(4, paymentMethodId);
                    ps.setDouble(5, total);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new HotelAppException("Не удалось создать бронирование.");
                        }
                        bookingId = keys.getLong(1);
                    }
                }

                try (PreparedStatement brPs = conn.prepareStatement(
                        "INSERT INTO BookingRoom (BookingID, RoomID) VALUES (?, ?)");
                     PreparedStatement rmPs = conn.prepareStatement(
                        "UPDATE Room SET IsAvailable = 0 WHERE ID = ?")) {
                    for (RoomItem room : cartItems) {
                        brPs.setLong(1, bookingId);
                        brPs.setInt(2, room.id());
                        brPs.addBatch();

                        rmPs.setInt(1, room.id());
                        rmPs.addBatch();
                    }
                    brPs.executeBatch();
                    rmPs.executeBatch();
                }

                conn.commit();
                return (int) bookingId;
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof HotelAppException hae) throw hae;
                throw new HotelAppException("Ошибка оформления заказа: " + e.getMessage(), e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (HotelAppException e) {
            throw e;
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка транзакции бронирования: " + e.getMessage(), e);
        }
    }

    public List<BookingSummary> listBookings(Integer filterGuestId) {
        StringBuilder sql = new StringBuilder(
            "SELECT b.ID, g.FullName, b.DateIn, b.DateOut, pm.Name AS PaymentMethod, " +
            "bs.Name AS Status, b.TotalPrice " +
            "FROM Booking b " +
            "JOIN Guest g ON b.GuestID = g.ID " +
            "JOIN PaymentMethod pm ON b.PaymentMethodID = pm.ID " +
            "JOIN BookingStatus bs ON b.StatusID = bs.ID "
        );
        if (filterGuestId != null) {
            sql.append("WHERE b.GuestID = ? ");
        }
        sql.append("ORDER BY b.ID DESC");

        List<BookingSummary> result = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (filterGuestId != null) {
                ps.setInt(1, filterGuestId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new BookingSummary(
                        rs.getInt("ID"),
                        rs.getString("FullName"),
                        rs.getString("DateIn"),
                        rs.getString("DateOut"),
                        rs.getString("PaymentMethod"),
                        rs.getString("Status"),
                        rs.getDouble("TotalPrice")
                    ));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка загрузки заказов: " + e.getMessage(), e);
        }
    }

    public void updateBookingStatus(int bookingId, int newStatusId) {
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE Booking SET StatusID = ? WHERE ID = ?")) {
                    ps.setInt(1, newStatusId);
                    ps.setInt(2, bookingId);
                    if (ps.executeUpdate() == 0) {
                        throw new HotelAppException("Заказ #" + bookingId + " не найден.");
                    }
                }
                if (newStatusId == 4) {
                    try (PreparedStatement freeRooms = conn.prepareStatement(
                        "UPDATE Room SET IsAvailable = 1 " +
                        "WHERE ID IN (SELECT RoomID FROM BookingRoom WHERE BookingID = ?)"
                    )) {
                        freeRooms.setInt(1, bookingId);
                        freeRooms.executeUpdate();
                    }
                }
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof HotelAppException hae) throw hae;
                throw new HotelAppException("Ошибка обновления статуса заказа: " + e.getMessage(), e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (HotelAppException e) {
            throw e;
        } catch (SQLException e) {
            throw new HotelAppException("Ошибка БД при изменении статуса: " + e.getMessage(), e);
        }
    }
}
