package com.campusmesh.dto;

/** Explicit availability result; an empty collection is never used as a proxy for availability. */
public record AvailabilityResponse(Long resourceId, boolean available, String reason) {
}
