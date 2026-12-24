package com.hotel.ui;

import com.hotel.db.DatabaseManager;
import com.hotel.exception.HotelAppException;
import com.hotel.model.*;
import com.hotel.service.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MainAppFrame extends JFrame {
    private final User currentUser;
    private final AuthService authService;
    private final RoomService roomService;
    private final CartService cartService = new CartService();
    private final BookingService bookingService;

    private final DefaultTableModel roomsModel = new DefaultTableModel(
        new Object[]{"ID", "Отель", "Категория", "Этаж", "Цена/ночь", "Статус"}, 0
    );
    private final JTable roomsTable = new JTable(roomsModel);

    private final DefaultTableModel cartModel = new DefaultTableModel(
        new Object[]{"ID", "Отель", "Категория", "Цена/ночь"}, 0
    );
    private final DefaultTableModel bookingsModel = new DefaultTableModel(
        new Object[]{"ID", "Гость", "Заезд", "Выезд", "Оплата", "Статус", "Сумма"}, 0
    );

    public MainAppFrame(User user, AuthService authService) {
        super("Система бронирования отелей — " + user.login() + " [" + user.role() + "]");
        this.currentUser = user;
        this.authService = authService;
        DatabaseManager db = new DatabaseManager("hotel_booking.db");
        this.roomService = new RoomService(db);
        this.bookingService = new BookingService(db);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(980, 620);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Каталог номеров", buildCatalogTab());
        tabs.addTab("Корзина и заказ", buildCartTab());
        tabs.addTab("Заказы", buildBookingsTab());
        if (user.isManagerOrAdmin()) {
            tabs.addTab("Управление номерами (Менеджер/Админ)", buildAdminRoomsTab());
        }

        add(tabs, BorderLayout.CENTER);
        add(buildTopBar(), BorderLayout.NORTH);

        refreshRooms("Все", "", false, "ID");
        refreshBookings();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bar.add(new JLabel("Пользователь: " + currentUser.login() + " (" + currentUser.role() + ")"));
        JButton logoutBtn = new JButton("Сменить аккаунт");
        logoutBtn.addActionListener(e -> {
            dispose();
            new StartAuthFrame(authService).setVisible(true);
        });
        bar.add(logoutBtn);
        return bar;
    }

    private JPanel buildCatalogTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JTextField searchField = new JTextField(14);
        JComboBox<String> categoryBox = new JComboBox<>(new String[]{"Все", "Standard", "Deluxe", "Suite"});
        JComboBox<String> sortBox = new JComboBox<>(new String[]{"ID", "Цена ↑", "Цена ↓", "Этаж ↑", "Категория"});
        JCheckBox onlyFreeBox = new JCheckBox("Только свободные", true);
        JButton findBtn = new JButton("Найти");
        JButton addCartBtn = new JButton("Добавить в корзину");

        filters.add(new JLabel("Поиск:")); filters.add(searchField);
        filters.add(new JLabel("Категория:")); filters.add(categoryBox);
        filters.add(new JLabel("Сортировка:")); filters.add(sortBox);
        filters.add(onlyFreeBox);
        filters.add(findBtn);
        filters.add(addCartBtn);

        Runnable reload = () -> {
            try {
                refreshRooms(
                    (String) categoryBox.getSelectedItem(),
                    searchField.getText(),
                    onlyFreeBox.isSelected(),
                    (String) sortBox.getSelectedItem()
                );
            } catch (HotelAppException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.WARNING_MESSAGE);
            }
        };

        findBtn.addActionListener(e -> reload.run());
        addCartBtn.addActionListener(e -> {
            int row = roomsTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Выберите номер в таблице.", "Внимание", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            try {
                RoomItem item = new RoomItem(
                    (int) roomsModel.getValueAt(row, 0),
                    1,
                    String.valueOf(roomsModel.getValueAt(row, 1)),
                    1,
                    String.valueOf(roomsModel.getValueAt(row, 2)),
                    (int) roomsModel.getValueAt(row, 3),
                    (double) roomsModel.getValueAt(row, 4),
                    "Свободен".equals(roomsModel.getValueAt(row, 5))
                );
                cartService.addToCart(item);
                refreshCart();
                JOptionPane.showMessageDialog(this, "Номер #" + item.id() + " добавлен в корзину.");
            } catch (HotelAppException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Невозможно добавить", JOptionPane.WARNING_MESSAGE);
            }
        });

        panel.add(filters, BorderLayout.NORTH);
        panel.add(new JScrollPane(roomsTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCartTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JTable cartTable = new JTable(cartModel);
        panel.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField dateInField = new JTextField("2027-01-10", 10);
        JTextField dateOutField = new JTextField("2027-01-13", 10);
        JComboBox<String> paymentBox = new JComboBox<>(new String[]{"1 - Card", "2 - Cash", "3 - Online"});
        JButton checkoutBtn = new JButton("Оформить заказ");

        bottom.add(new JLabel("Заезд:")); bottom.add(dateInField);
        bottom.add(new JLabel("Выезд:")); bottom.add(dateOutField);
        bottom.add(new JLabel("Оплата:")); bottom.add(paymentBox);
        bottom.add(checkoutBtn);

        checkoutBtn.addActionListener(e -> {
            try {
                int guestId = currentUser.guestId() != null ? currentUser.guestId() : 1;
                int payId = Integer.parseInt(((String) paymentBox.getSelectedItem()).substring(0, 1));
                int bookingId = bookingService.checkout(guestId, cartService.getItems(), dateInField.getText(), dateOutField.getText(), payId);
                cartService.clear();
                refreshCart();
                refreshRooms("Все", "", true, "ID");
                refreshBookings();
                JOptionPane.showMessageDialog(this, "Заказ #" + bookingId + " успешно оформлен!");
            } catch (HotelAppException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка оформления", JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Проверьте формат дат (ГГГГ-ММ-ДД).", "Ошибка ввода", JOptionPane.ERROR_MESSAGE);
            }
        });

        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildBookingsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JTable table = new JTable(bookingsModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshBtn = new JButton("Обновить");
        bottom.add(refreshBtn);
        refreshBtn.addActionListener(e -> refreshBookings());

        if (currentUser.isManagerOrAdmin()) {
            JComboBox<String> statusBox = new JComboBox<>(new String[]{"1 - Pending", "2 - Paid", "3 - Confirmed", "4 - Cancelled"});
            JButton changeStatusBtn = new JButton("Изменить статус заказа");
            bottom.add(statusBox);
            bottom.add(changeStatusBtn);

            changeStatusBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0) return;
                try {
                    int bookingId = (int) bookingsModel.getValueAt(row, 0);
                    int statusId = Integer.parseInt(((String) statusBox.getSelectedItem()).substring(0, 1));
                    bookingService.updateBookingStatus(bookingId, statusId);
                    refreshBookings();
                    refreshRooms("Все", "", false, "ID");
                    JOptionPane.showMessageDialog(this, "Статус заказа #" + bookingId + " обновлён.");
                } catch (HotelAppException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.WARNING_MESSAGE);
                }
            });
        }

        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildAdminRoomsTab() {
        JPanel panel = new JPanel(new GridLayout(7, 2, 8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JTextField roomIdField = new JTextField();
        JComboBox<String> catBox = new JComboBox<>(new String[]{"1 - Standard", "2 - Deluxe", "3 - Suite"});
        JTextField floorField = new JTextField("3");
        JTextField priceField = new JTextField("120.0");
        JCheckBox availBox = new JCheckBox("Свободен", true);
        JButton addBtn = new JButton("Добавить номер");
        JButton updateBtn = new JButton("Обновить номер по ID");

        panel.add(new JLabel("ID номера (для обновления):")); panel.add(roomIdField);
        panel.add(new JLabel("Категория:")); panel.add(catBox);
        panel.add(new JLabel("Этаж:")); panel.add(floorField);
        panel.add(new JLabel("Цена за ночь:")); panel.add(priceField);
        panel.add(new JLabel("Доступность:")); panel.add(availBox);
        panel.add(addBtn); panel.add(updateBtn);

        addBtn.addActionListener(e -> {
            try {
                int catId = Integer.parseInt(((String) catBox.getSelectedItem()).substring(0, 1));
                int floor = Integer.parseInt(floorField.getText().trim());
                double price = Double.parseDouble(priceField.getText().trim());
                int id = roomService.addRoom(1, catId, floor, price, availBox.isSelected());
                refreshRooms("Все", "", false, "ID");
                JOptionPane.showMessageDialog(this, "Добавлен номер #" + id);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка добавления: " + ex.getMessage(), "Ошибка", JOptionPane.WARNING_MESSAGE);
            }
        });

        updateBtn.addActionListener(e -> {
            try {
                int roomId = Integer.parseInt(roomIdField.getText().trim());
                int catId = Integer.parseInt(((String) catBox.getSelectedItem()).substring(0, 1));
                int floor = Integer.parseInt(floorField.getText().trim());
                double price = Double.parseDouble(priceField.getText().trim());
                roomService.updateRoom(roomId, catId, floor, price, availBox.isSelected());
                refreshRooms("Все", "", false, "ID");
                JOptionPane.showMessageDialog(this, "Номер #" + roomId + " обновлён.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка обновления: " + ex.getMessage(), "Ошибка", JOptionPane.WARNING_MESSAGE);
            }
        });

        return panel;
    }

    private void refreshRooms(String category, String query, boolean onlyFree, String sortBy) {
        roomsModel.setRowCount(0);
        List<RoomItem> list = roomService.searchRooms(query, category, onlyFree, sortBy);
        for (RoomItem r : list) {
            roomsModel.addRow(new Object[]{
                r.id(), r.hotelName(), r.categoryName(), r.floor(), r.pricePerNight(), r.available() ? "Свободен" : "Занят"
            });
        }
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        for (RoomItem r : cartService.getItems()) {
            cartModel.addRow(new Object[]{r.id(), r.hotelName(), r.categoryName(), r.pricePerNight()});
        }
    }

    private void refreshBookings() {
        bookingsModel.setRowCount(0);
        Integer filterGuest = currentUser.isManagerOrAdmin() ? null : currentUser.guestId();
        for (BookingSummary b : bookingService.listBookings(filterGuest)) {
            bookingsModel.addRow(new Object[]{
                b.id(), b.guestName(), b.dateIn(), b.dateOut(), b.paymentMethod(), b.status(), b.totalPrice()
            });
        }
    }
}
