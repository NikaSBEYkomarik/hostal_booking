package com.hotel.ui;

import com.hotel.exception.HotelAppException;
import com.hotel.model.User;
import com.hotel.service.AuthService;

import javax.swing.*;
import java.awt.*;

public class StartAuthFrame extends JFrame {
    private final AuthService authService;

    public StartAuthFrame(AuthService authService) {
        super("Отель — Вход или регистрация");
        this.authService = authService;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(460, 380);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Войти", buildLoginPanel());
        tabs.addTab("Регистрация", buildRegisterPanel());
        add(tabs);
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField loginField = new JTextField(18);
        JPasswordField passwordField = new JPasswordField(18);
        JButton loginBtn = new JButton("Войти");

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Логин:"), gbc);
        gbc.gridx = 1;
        panel.add(loginField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Пароль:"), gbc);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        panel.add(loginBtn, gbc);

        loginBtn.addActionListener(e -> {
            try {
                User user = authService.login(loginField.getText(), new String(passwordField.getPassword()));
                dispose();
                new MainAppFrame(user, authService).setVisible(true);
            } catch (HotelAppException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка входа", JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Непредвиденная ошибка: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });

        return panel;
    }

    private JPanel buildRegisterPanel() {
        JPanel panel = new JPanel(new GridLayout(7, 2, 8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JTextField loginField = new JTextField();
        JPasswordField passField = new JPasswordField();
        JTextField nameField = new JTextField();
        JTextField passportField = new JTextField();
        JTextField emailField = new JTextField();
        JTextField phoneField = new JTextField();
        JButton regBtn = new JButton("Зарегистрироваться");

        panel.add(new JLabel("Логин:")); panel.add(loginField);
        panel.add(new JLabel("Пароль:")); panel.add(passField);
        panel.add(new JLabel("ФИО:")); panel.add(nameField);
        panel.add(new JLabel("Паспорт:")); panel.add(passportField);
        panel.add(new JLabel("Email:")); panel.add(emailField);
        panel.add(new JLabel("Телефон:")); panel.add(phoneField);
        panel.add(new JLabel("")); panel.add(regBtn);

        regBtn.addActionListener(e -> {
            try {
                User user = authService.register(
                    loginField.getText(),
                    new String(passField.getPassword()),
                    nameField.getText(),
                    passportField.getText(),
                    emailField.getText(),
                    phoneField.getText()
                );
                JOptionPane.showMessageDialog(this, "Регистрация успешна! Добро пожаловать, " + user.login());
                dispose();
                new MainAppFrame(user, authService).setVisible(true);
            } catch (HotelAppException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка регистрации", JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Непредвиденная ошибка: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });

        return panel;
    }
}
