package com.campusmesh.controller;

import com.campusmesh.service.BookingRequestService;
import com.campusmesh.dto.AvailabilityResponse;
import com.campusmesh.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/booking-requests")
public class BookingRequestController {

    private final BookingRequestService bookingRequestService;

    public BookingRequestController(
            BookingRequestService bookingRequestService) {

        this.bookingRequestService = bookingRequestService;
    }

    // CREATE BOOKING REQUEST
    @PostMapping
    public ResponseEntity<String> createBookingRequest(
            @RequestParam Long resourceId,
            @RequestParam String purpose,
            @RequestParam int participantCount,
            @RequestParam LocalDateTime startAt,
            @RequestParam LocalDateTime endAt,
            @RequestParam(defaultValue = "NORMAL") String priority,
            Authentication authentication) {

        int result = bookingRequestService.createBookingRequest(
                authentication.getName(),
                resourceId,
                purpose,
                participantCount,
                startAt,
                endAt,
                priority
        );

        if (result == 1) {
            return ResponseEntity.status(201).body("Booking request created successfully!");
        }

        if(result==-9) return ResponseEntity.badRequest().body("Choose a future interval within the campus duration limit");
        if(result==-10) return ResponseEntity.status(409).body("Check capacity, maintenance and opening hours");
        if (result == -1) {
            return ResponseEntity.badRequest().body("Participant count must be greater than 0");
        }

        if (result == -2) {
            return ResponseEntity.badRequest().body("End time must be after start time");
        }

        if (result == -3) {
            return ResponseEntity.badRequest().body("Invalid booking priority");
        }

        if (result == -4) {
            return ResponseEntity.badRequest().body("Requester name is required");
        }

        if (result == -5) {
            return ResponseEntity.badRequest().body("Purpose is required");
        }

        if (result == -6) {
            return ResponseEntity.badRequest().body("Requester name must not exceed 100 characters");
        }

        if (result == -7) {
            return ResponseEntity.badRequest().body("Purpose must not exceed 255 characters");
        }

        if (result == -8) {
            return ResponseEntity.status(409).body("Booking conflict detected");
        }

        if (result == 0) {
            return ResponseEntity.status(404).body("Resource not found");
        }

        return ResponseEntity.badRequest().body("Failed to create booking request");
    }

    // GET ALL BOOKING REQUESTS
    @GetMapping
    public List<Map<String, Object>> getAllBookingRequests(Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return bookingRequestService.getAllBookingRequests();
        }
        return bookingRequestService.getBookingRequestsForUser(authentication.getName());
    }

    // GET BOOKING REQUEST BY ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getBookingRequestById(
            @PathVariable Long id,
            Authentication authentication) {
        Map<String, Object> booking = bookingRequestService.getBookingRequestById(id);
        if (booking == null) {
            return ResponseEntity.notFound().build();
        }
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !authentication.getName().equals(booking.get("requester_name"))) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(booking);
    }

    // FIND ALTERNATIVE RESOURCES
    @GetMapping("/schedule")
    public List<Map<String,Object>> schedule(@RequestParam java.time.LocalDate day){
        return bookingRequestService.schedule(day);
    }

    @GetMapping("/slots")
    public List<Map<String,Object>> slots(@RequestParam Long resourceId,@RequestParam LocalDateTime startAt,
            @RequestParam LocalDateTime endAt,@RequestParam(defaultValue="1") int participantCount){
        return bookingRequestService.slots(resourceId,startAt,endAt,participantCount);
    }

    @PutMapping("/{id}/reject")
    public ResponseEntity<?> reject(@PathVariable Long id,@RequestParam String reason,Authentication auth){
        if(auth.getAuthorities().stream().noneMatch(a->a.getAuthority().equals("ROLE_ADMIN"))) return ResponseEntity.status(403).build();
        if(reason.isBlank() || reason.length()>500) return ResponseEntity.badRequest().build();
        return bookingRequestService.updateBookingRequestStatus(id,"REJECTED",reason,auth.getName())==1 ?
            ResponseEntity.ok().build():ResponseEntity.status(409).build();
    }

    @GetMapping("/alternatives")
    public List<Map<String, Object>> findAlternativeResources(@RequestParam(defaultValue="1") int participantCount,
            @RequestParam Long resourceId,
            @RequestParam LocalDateTime startAt,
            @RequestParam LocalDateTime endAt) {

        if(participantCount<1) throw new IllegalArgumentException();
        return bookingRequestService.findAlternativeResources(
                resourceId,
                startAt,
                endAt
        ).stream().filter(r -> r.get("capacity")==null || ((Number)r.get("capacity")).intValue()>=participantCount).limit(5).toList();
    }

    @GetMapping("/confirmed")
    public List<Map<String, Object>> getConfirmedBookings() {
        return bookingRequestService.findConfirmedBookings();
    }

    @GetMapping("/utilization")
    public List<Map<String, Object>> getUtilizationReport() {
        return bookingRequestService.getUtilizationReport();
    }

    @GetMapping("/availability")
    public ResponseEntity<?> checkResourceAvailability(@RequestParam(defaultValue="1") int participantCount,
            @RequestParam Long resourceId,
            @RequestParam LocalDateTime startAt,
            @RequestParam LocalDateTime endAt) {

        AvailabilityResponse availability = bookingRequestService.findResourceAvailability(
                resourceId, startAt, endAt,participantCount
        );
        if (availability == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse(404, "Resource not found"));
        }
        return ResponseEntity.ok(new ApiResponse(true, 200, "Availability checked", availability));
    }

    @GetMapping("/simulate")
    public List<Map<String, Object>> simulateBooking(
            @RequestParam Long resourceId,
            @RequestParam LocalDateTime startAt,
            @RequestParam LocalDateTime endAt) {

        return bookingRequestService.simulateBooking(
                resourceId, startAt, endAt
        );
    }

    // UPDATE BOOKING REQUEST STATUS
    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse> updateBookingRequestStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && (!"CANCELLED".equalsIgnoreCase(status)
                || !bookingRequestService.isOwnedBy(id, authentication.getName()))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(403,
                            "You can only cancel your own bookings"));
        }

        if("REJECTED".equalsIgnoreCase(status.trim())) return ResponseEntity.badRequest().body(new ApiResponse(400,"Supply a rejection reason"));
        int result = isAdmin ? bookingRequestService.updateBookingRequestStatus(id,status,null,authentication.getName()) :
            bookingRequestService.updateBookingRequestStatus(id,status);

        if (result == 1) {
            return ResponseEntity.ok(new ApiResponse(200,
                    "Booking request status updated successfully!"));
        }

        if (result == -1) {
            return ResponseEntity.badRequest().body(new ApiResponse(400,
                    "Invalid booking request status"));
        }

        if(result==-10) return ResponseEntity.status(409).body(new ApiResponse(409,"Resource unavailable or start time passed"));
        if (result == -2) {
            return ResponseEntity.badRequest().body(new ApiResponse(400,
                    "Invalid booking status transition"));
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(404, "Booking request not found"));
    }
}
