package com.hotel;

import com.hotel.db.DatabaseManager;
import com.hotel.exception.HotelAppException;
import com.hotel.model.RoomItem;
import com.hotel.model.User;
import com.hotel.service.*;
import org.junit.jupiter.api.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HotelSystemTest {
    private Path tempDb;
    private DatabaseManager db;
    private AuthService authService;
    private RoomService roomService;
    private BookingService bookingService;

    @BeforeEach
    void setUp() throws Exception {
        tempDb = Files.createTempFile("hotel_test_", ".db");
        db = new DatabaseManager(tempDb.toString());
        db.initialize();
        authService = new AuthService(db);
        roomService = new RoomService(db);
        bookingService = new BookingService(db);
    }

    @AfterEach
    void tearDown() throws Exception {
        Files.deleteIfExists(tempDb);
    }

    @Test
    void unitAuthLoginSuccessAndFailure() {
        User admin = authService.login("admin", "admin123");
        assertEquals("ADMIN", admin.role());
        assertThrows(HotelAppException.class, () -> authService.login("admin", "wrong"));
    }

    @Test
    void unitCartPreventDuplicateAndUnavailable() {
        CartService cart = new CartService();
        RoomItem freeRoom = new RoomItem(1, 1, "Grand Plaza Hotel", 1, "Standard", 2, 80.0, true);
        RoomItem busyRoom = new RoomItem(2, 1, "Grand Plaza Hotel", 2, "Deluxe", 4, 150.0, false);

        cart.addToCart(freeRoom);
        assertEquals(1, cart.getItems().size());
        assertThrows(HotelAppException.class, () -> cart.addToCart(freeRoom));
        assertThrows(HotelAppException.class, () -> cart.addToCart(busyRoom));
    }

    @Test
    void blackBoxFilterSortCheckoutAndCancelReleasesRoom() {
        List<RoomItem> sorted = roomService.searchRooms("", "Все", true, "Цена ↑");
        assertFalse(sorted.isEmpty());
        assertTrue(sorted.get(0).pricePerNight() <= sorted.get(sorted.size() - 1).pricePerNight());

        RoomItem target = sorted.get(0);
        int bookingId = bookingService.checkout(3, List.of(target), "2027-02-01", "2027-02-03", 1);
        assertTrue(bookingId > 0);

        List<RoomItem> freeAfter = roomService.searchRooms("", "Все", true, "ID");
        assertTrue(freeAfter.stream().noneMatch(r -> r.id() == target.id()));

        bookingService.updateBookingStatus(bookingId, 4);
        List<RoomItem> freeAfterCancel = roomService.searchRooms("", "Все", true, "ID");
        assertTrue(freeAfterCancel.stream().anyMatch(r -> r.id() == target.id()));
    }
}
