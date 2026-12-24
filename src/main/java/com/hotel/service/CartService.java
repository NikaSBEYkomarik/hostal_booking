package com.hotel.service;

import com.hotel.exception.HotelAppException;
import com.hotel.model.RoomItem;

import java.util.*;

public class CartService {
    private final Map<Integer, RoomItem> items = new LinkedHashMap<>();

    public void addToCart(RoomItem room) {
        if (room == null) {
            throw new HotelAppException("Выберите номер для добавления в корзину.");
        }
        if (!room.available()) {
            throw new HotelAppException("Номер #" + room.id() + " уже занят и недоступен для бронирования.");
        }
        if (items.containsKey(room.id())) {
            throw new HotelAppException("Номер #" + room.id() + " уже добавлен в корзину.");
        }
        items.put(room.id(), room);
    }

    public void removeFromCart(int roomId) {
        items.remove(roomId);
    }

    public void clear() {
        items.clear();
    }

    public List<RoomItem> getItems() {
        return List.copyOf(items.values());
    }

    public double getTotalForNights(int nights) {
        if (nights <= 0) {
            throw new HotelAppException("Количество ночей должно быть больше 0.");
        }
        return items.values().stream().mapToDouble(RoomItem::pricePerNight).sum() * nights;
    }
}
