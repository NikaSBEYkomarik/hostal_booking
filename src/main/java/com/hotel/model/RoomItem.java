package com.hotel.model;

public record RoomItem(
    int id,
    int hotelId,
    String hotelName,
    int categoryId,
    String categoryName,
    int floor,
    double pricePerNight,
    boolean available
) {}
