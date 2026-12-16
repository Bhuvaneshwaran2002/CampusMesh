package com.campusmesh.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;

@Repository
public class AuditLogRepository {

    private final JdbcTemplate jdbcTemplate;

    public AuditLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int createAuditLog(
            Long userId,
            String action,
            String entityType,
            Long entityId,
            String details) {

        String sql = """
                INSERT INTO audit_logs
                (
                    user_id,
                    action,
                    entity_type,
                    entity_id,
                    details
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                userId,
                action,
                entityType,
                entityId,
                details
        );
    }
    public List<Map<String, Object>> findAll() {

        String sql = """
            SELECT
                id,
                user_id,
                action,
                entity_type,
                entity_id,
                details,
                created_at
            FROM audit_logs
            ORDER BY id DESC
            """;

        return jdbcTemplate.queryForList(sql);
    }
}