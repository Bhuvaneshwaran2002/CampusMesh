package com.campusmesh.service;

import com.campusmesh.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public int createNotification(
            Long userId,
            String message,
            String type) {

        if (userId == null) {
            return -1;
        }

        if (message == null || message.isBlank() || message.length()>500) {
            return -2;
        }

        if (type == null || type.isBlank() || type.length()>50) {
            return -3;
        }

        return notificationRepository.createNotification(
                userId,
                message,
                type
        );
    }
    public List<Map<String, Object>> findByUserId(Long userId) {

        if (userId == null) {
            return List.of();
        }

        return notificationRepository.findByUserId(userId);
    }
    public int markAsRead(Long notificationId) {

        if (notificationId == null) {
            return -1;
        }

        return notificationRepository.markAsRead(notificationId);
    }

    public boolean belongsToUser(Long notificationId, Long userId) {
        if (notificationId == null || userId == null) {
            return false;
        }
        Long ownerId = notificationRepository.findUserIdByNotificationId(notificationId);
        return userId.equals(ownerId);
    }
}
