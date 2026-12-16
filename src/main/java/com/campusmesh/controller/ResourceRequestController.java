package com.campusmesh.controller;

import com.campusmesh.dto.ApiResponse;
import com.campusmesh.service.ResourceRequestService;
import com.campusmesh.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resource-requests")
public class ResourceRequestController {

    private final ResourceRequestService resourceRequestService;
    private final UserService userService;

    private final com.campusmesh.service.AuditLogService audit;
    private final com.campusmesh.messaging.KafkaProducerService events;
    public ResourceRequestController(
            ResourceRequestService resourceRequestService,
            UserService userService, com.campusmesh.service.AuditLogService audit,
            com.campusmesh.messaging.KafkaProducerService events) {
        this.audit=audit;
        this.events=events;

        this.resourceRequestService = resourceRequestService;
        this.userService = userService;
    }

    // CREATE REQUEST
    @PostMapping
    public ResponseEntity<ApiResponse> createRequest(
            @RequestParam Long resourceId,
            Authentication authentication) {

        Map<String, Object> user = userService.findUserByUsername(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(403, "Authenticated user not found"));
        }

        int result = resourceRequestService.createRequest(
                resourceId,
                authentication.getName(),
                String.valueOf(user.get("full_name"))
        );

        if (result == 0) {
            return ResponseEntity.status(404)
                    .body(new ApiResponse(
                            404,
                            "Resource not found."
                    ));
        }

        if (result == -2) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(
                            400,
                            "You cannot request your own resource."
                    ));
        }

        if (result == -1) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(
                            400,
                            "You have already requested this resource."
                    ));
        }

        if (result == 1) {
            return ResponseEntity.ok(
                    new ApiResponse(
                            200,
                            "Resource request created successfully!"
                    )
            );
        }

        return ResponseEntity.internalServerError()
                .body(new ApiResponse(
                        500,
                        "Failed to create resource request."
                ));
    }

    // GET ALL REQUESTS
    @GetMapping
    public List<Map<String, Object>> getAllRequests(Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return isAdmin
                ? resourceRequestService.getAllRequests()
                : resourceRequestService.getRequestsForUser(authentication.getName());
    }

    // GET REQUEST BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getRequestById(
            @PathVariable Long id,
            Authentication authentication) {

        Map<String, Object> request =
                resourceRequestService.getRequestById(id);

        if (request == null) {
            return ResponseEntity.notFound().build();
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !authentication.getName().equals(request.get("requester_name"))) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(request);
    }

    // UPDATE REQUEST STATUS
    @org.springframework.transaction.annotation.Transactional
    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Authentication authentication) {

        String currentUsername = authentication.getName();

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        // Non-admin users can only cancel their own pending requests.
        if (!isAdmin) {

            if (!"CANCELLED".equalsIgnoreCase(status)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse(
                                403,
                                "You can only cancel your own resource requests."
                        ));
            }

            Long currentUserId =
                    userService.findUserId(currentUsername);

            if (currentUserId == null) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse(
                                403,
                                "User not found."
                        ));
            }

            Map<String, Object> request =
                    resourceRequestService.getRequestById(id);

            if (request == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse(
                                404,
                                "Resource request not found."
                        ));
            }

            String requesterUsername = String.valueOf(request.get("requester_name"));
            if (!currentUsername.equals(requesterUsername)) {

                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse(
                                403,
                                "You can only cancel your own resource requests."
                        ));
            }
        }

        int result =
                resourceRequestService.updateStatus(id, status);

        if (result == 0) {
            return ResponseEntity.status(404)
                    .body(new ApiResponse(
                            404,
                            "Resource request not found."
                    ));
        }

        if (result == -1) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(
                            400,
                            "Only PENDING requests can be updated."
                    ));
        }

        if (result == -2) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(400, "Invalid resource request status"));
        }

        var row=resourceRequestService.getRequestById(id);
        String action="ACCESS_"+status.trim().toUpperCase(java.util.Locale.ROOT);
        audit.record(currentUsername,action,"RESOURCE_REQUEST",id,"Decision recorded");
        events.sendBookingEvent(new com.campusmesh.messaging.BookingEvent(action,null,(String)row.get("requester_name"),((Number)row.get("resource_id")).longValue()));
        return ResponseEntity.ok(
                new ApiResponse(
                        200,
                        "Resource request status updated successfully!"
                )
        );
    }

    // DELETE REQUEST
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteRequest(
            @PathVariable Long id) {

        int result =
                resourceRequestService.deleteRequest(id);

        if (result == 1) {
            return ResponseEntity.ok(
                    new ApiResponse(
                            200,
                            "Resource request deleted successfully!"
                    )
            );
        }

        return ResponseEntity.status(404)
                .body(new ApiResponse(
                        404,
                        "Resource request not found."
                ));
    }
}
