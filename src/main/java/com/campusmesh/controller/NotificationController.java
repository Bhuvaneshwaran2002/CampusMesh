package com.campusmesh.controller;

import com.campusmesh.service.NotificationService;
import com.campusmesh.service.UserService;
import com.campusmesh.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createNotification(
            @RequestParam Long userId,
            @RequestParam String message,
            @RequestParam String type) {

        int result = notificationService.createNotification(
                userId, message, type
        );

        return result==1 ? ResponseEntity.status(201).body(new ApiResponse(201,"Notification created"))
            : error(HttpStatus.BAD_REQUEST,"Invalid notification");
    }
    @GetMapping("/{userId}")
    public ResponseEntity<?> getUserNotifications(
            @PathVariable Long userId, Authentication authentication) {

        if (!userId.equals(userService.findUserId(authentication.getName()))) {
            return error(HttpStatus.FORBIDDEN, "You can only view your own notifications");
        }

        return ResponseEntity.ok(new ApiResponse(true, 200, "Notifications retrieved successfully",
                notificationService.findByUserId(userId)));
    }
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<?> markAsRead(
            @PathVariable Long notificationId, Authentication authentication) {

        Long currentUserId = userService.findUserId(authentication.getName());
        if (!notificationService.belongsToUser(notificationId, currentUserId)) {
            return error(HttpStatus.FORBIDDEN, "You can only update your own notifications");
        }

        int result = notificationService.markAsRead(notificationId);

        if (result == 1) {
            return ResponseEntity.ok(new ApiResponse(true, 200, "Notification marked as read", null));
        }

        if (result == 0) {
            return error(HttpStatus.NOT_FOUND, "Notification not found");
        }

        return error(HttpStatus.BAD_REQUEST, "Invalid notification ID");
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private ResponseEntity<ApiResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiResponse(false, status.value(), message, null));
    }
}
