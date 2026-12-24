package com.hotel;

import com.hotel.db.DatabaseManager;
import com.hotel.service.AuthService;
import com.hotel.ui.StartAuthFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseManager db = new DatabaseManager("hotel_booking.db");
                db.initialize();
                AuthService authService = new AuthService(db);
                new StartAuthFrame(authService).setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Критическая ошибка запуска: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
