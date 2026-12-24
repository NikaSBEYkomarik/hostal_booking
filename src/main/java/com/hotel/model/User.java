package com.hotel.model;

public record User(int id, String login, String role, Integer guestId) {
    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }
    public boolean isManagerOrAdmin() {
        return "ADMIN".equalsIgnoreCase(role) || "MANAGER".equalsIgnoreCase(role);
    }
}
