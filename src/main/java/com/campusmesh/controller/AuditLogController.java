package com.campusmesh.controller;

import com.campusmesh.service.AuditLogService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<Map<String, Object>> getAllAuditLogs() {
        return auditLogService.findAll();
    }
}