package com.campusmesh.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ResourceRequestRepository {

    private final JdbcTemplate jdbcTemplate;

    public ResourceRequestRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // CREATE REQUEST
    public int createRequest(Long resourceId, String requesterName) {

        String sql = """
                INSERT INTO resource_requests
                (resource_id, requester_name)
                VALUES (?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                resourceId,
                requesterName
        );
    }

    // GET ALL REQUESTS
    public List<Map<String, Object>> findAll() {

        String sql = """
                SELECT
                    id,
                    resource_id,
                    requester_name,
                    status,
                    requested_at,
                    updated_at
                FROM resource_requests
                ORDER BY id
                """;

        return jdbcTemplate.queryForList(sql);
    }

    public List<Map<String, Object>> findByRequester(String requesterName) {
        String sql = """
                SELECT id, resource_id, requester_name, status, requested_at, updated_at
                FROM resource_requests
                WHERE requester_name = ?
                ORDER BY id DESC
                """;
        return jdbcTemplate.queryForList(sql, requesterName);
    }

    // GET REQUEST BY ID
    public Map<String, Object> findById(Long id) {

        String sql = """
                SELECT
                    id,
                    resource_id,
                    requester_name,
                    status,
                    requested_at,
                    updated_at
                FROM resource_requests
                WHERE id = ?
                """;

        List<Map<String, Object>> results =
                jdbcTemplate.queryForList(sql, id);

        if (results.isEmpty()) {
            return null;
        }

        return results.get(0);
    }

    public String findStatusById(Long id) {

        String sql = """
            SELECT status
            FROM resource_requests
            WHERE id = ?
            """;

        List<Map<String, Object>> results =
                jdbcTemplate.queryForList(sql, id);

        if (results.isEmpty()) {
            return null;
        }

        return (String) results.get(0).get("status");
    }
    public boolean existsByResourceAndRequester(
            Long resourceId,
            String requesterName
    ) {

        String sql = """
            SELECT COUNT(*)
            FROM resource_requests
            WHERE resource_id = ?
              AND requester_name = ?
            """;

        Integer count = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                resourceId,
                requesterName
        );

        return count != null && count > 0;
    }

    // UPDATE REQUEST STATUS
    public int updateStatus(Long id, String status) {

        String sql = """
                UPDATE resource_requests
                SET status = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status='PENDING'
                """;

        return jdbcTemplate.update(
                sql,
                status,
                id
        );
    }

    // DELETE REQUEST
    public int deleteRequest(Long id) {

        String sql = """
                DELETE FROM resource_requests
                WHERE id = ?
                """;

        return jdbcTemplate.update(sql, id);
    }
}
