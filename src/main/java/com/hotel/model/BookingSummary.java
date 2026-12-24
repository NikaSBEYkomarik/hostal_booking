package com.hotel.model;

public record BookingSummary(
    int id,
    String guestName,
    String dateIn,
    String dateOut,
    String paymentMethod,
    String status,
    double totalPrice
) {}
