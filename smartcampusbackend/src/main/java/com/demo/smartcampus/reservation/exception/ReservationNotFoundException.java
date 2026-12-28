package com.demo.smartcampus.reservation.exception;

import java.util.UUID;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(UUID id) {
        super("Reservation or invitation not found: " + id);
    }
}
