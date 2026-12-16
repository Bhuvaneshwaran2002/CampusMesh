package com.campusmesh.messaging;

import java.time.Instant;
import java.util.UUID;

/** JSON payload sent to the campusmesh-events topic. */
public record BookingEvent(
        UUID eventId,
        String eventType,
        Long bookingId,
        Long userId,
        String username,
        Long resourceId,
        Instant timestamp,
        String status) {

    public BookingEvent(String eventType, Long bookingId, String username, Long resourceId) {
        this(UUID.randomUUID(), eventType, bookingId, null, username, resourceId, Instant.now(), null);
    }

    public BookingEvent(String eventType, Long bookingId, Long userId, String username, Long resourceId, String status) {
        this(UUID.randomUUID(), eventType, bookingId, userId, username, resourceId, Instant.now(), status);
    }
}
