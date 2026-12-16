package com.campusmesh.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class NotificationRepository {

    private final JdbcTemplate jdbcTemplate;
    @org.springframework.beans.factory.annotation.Value("${app.events.outbox-enabled:true}")
    private boolean outboxEnabled = true;

    public NotificationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @org.springframework.transaction.annotation.Transactional
    public int createNotification(
            Long userId,
            String message,
            String type) {

        String sql = """
                INSERT INTO notifications
                (
                    user_id,
                    message,
                    type
                )
                VALUES (?, ?, ?)
                """;

        int created=jdbcTemplate.update(sql,userId,message,type);
        if (!outboxEnabled) return created;
        var id=java.util.UUID.randomUUID();
        jdbcTemplate.update("""
            insert into booking_outbox(event_id,payload)
            values (?,json_build_object('eventId',?::uuid,'eventType','NOTIFICATION_CREATED',
              'userId',?::bigint,'timestamp',current_timestamp)::text)
            """,id,id,userId);
        return created;
    }
    public List<Map<String, Object>> findByUserId(Long userId) {

        String sql = """
            SELECT
                id,
                user_id,
                message,
                type,
                is_read,
                created_at
            FROM notifications
            WHERE user_id = ?
            ORDER BY id DESC
            """;

        return jdbcTemplate.queryForList(sql, userId);
    }
    public int markAsRead(Long notificationId) {

        String sql = """
            UPDATE notifications
            SET is_read = TRUE
            WHERE id = ?
            """;

        return jdbcTemplate.update(sql, notificationId);
    }

    public Long findUserIdByNotificationId(Long notificationId) {
        String sql = "SELECT user_id FROM notifications WHERE id = ?";
        List<Long> results = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getLong("user_id"), notificationId);
        return results.isEmpty() ? null : results.get(0);
    }
}
