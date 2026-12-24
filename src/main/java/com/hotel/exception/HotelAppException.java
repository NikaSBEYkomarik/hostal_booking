package com.hotel.exception;

public class HotelAppException extends RuntimeException {
    public HotelAppException(String message) {
        super(message);
    }
    public HotelAppException(String message, Throwable cause) {
        super(message, cause);
    }
}
