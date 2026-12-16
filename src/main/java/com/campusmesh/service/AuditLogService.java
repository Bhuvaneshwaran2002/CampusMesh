package com.campusmesh.service;

import com.campusmesh.repository.AuditLogRepository;
import com.campusmesh.repository.UserRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    public int createAuditLog(
            Long userId,
            String action,
            String entityType,
            Long entityId,
            String details) {

        if (action == null || action.isBlank()) {
            return -1;
        }

        if (entityType == null || entityType.isBlank()) {
            return -2;
        }

        return auditLogRepository.createAuditLog(
                userId,
                action,
                entityType,
                entityId,
                details
        );
    }
    public List<Map<String, Object>> findAll() {
        return auditLogRepository.findAll();
    }

    public void record(String username, String action, String entityType, Long entityId, String details) {
        Long userId = username == null ? null : userRepository.findIdByUsername(username);
        createAuditLog(userId, action, entityType, entityId, details);
    }
}
