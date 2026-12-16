package com.campusmesh.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ResourceRepository {

    private final JdbcTemplate jdbcTemplate;

    public ResourceRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long save(Long id,com.campusmesh.dto.ResourceRequest r){
        if(id==null) id=jdbcTemplate.queryForObject("insert into resources(title,description,owner_name,category) values(?,?,?,?) returning id",Long.class,r.getTitle(),r.getDescription(),r.getOwnerName(),r.getCategory());
        int changed=jdbcTemplate.update("""
            update resources set title=?,description=?,owner_name=?,category=?,location=?,capacity=?,
            maintenance_from=?,maintenance_until=?,active=coalesce(?,active),maintenance=coalesce(?,maintenance),opens=coalesce(?,'00:00'::time),
            closes=coalesce(?,'24:00'::time),updated_at=current_timestamp where id=?
            """,r.getTitle(),r.getDescription(),r.getOwnerName(),r.getCategory(),r.location,r.capacity,r.maintenanceFrom,r.maintenanceUntil,r.active,r.maintenance,r.opens,r.closes,id);
        return changed==1?id:0;
    }
    // CREATE
    public int createResource(
            String title,
            String description,
            String ownerName,
            String category
    ) {

        String sql = """
                INSERT INTO resources
                (title, description, owner_name, category)
                VALUES (?, ?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                title,
                description,
                ownerName,
                category
        );
    }

    // GET ALL
    public List<Map<String, Object>> findAll() {

        String sql = """
                SELECT id, title, description, owner_name, category, created_at, active, maintenance, location, capacity, opens::text, closes::text, updated_at,
                  to_char(maintenance_from,'YYYY-MM-DD"T"HH24:MI') maintenance_from,
                  to_char(maintenance_until,'YYYY-MM-DD"T"HH24:MI') maintenance_until
                FROM resources
                ORDER BY id
                """;

        return jdbcTemplate.queryForList(sql);
    }

    // GET BY ID
    public Map<String, Object> findById(Long id) {

        String sql = """
                SELECT id, title, description, owner_name, category, created_at, active, maintenance, location, capacity, opens::text, closes::text, updated_at,
                  to_char(maintenance_from,'YYYY-MM-DD"T"HH24:MI') maintenance_from,
                  to_char(maintenance_until,'YYYY-MM-DD"T"HH24:MI') maintenance_until
                FROM resources
                WHERE id = ?
                """;

        List<Map<String, Object>> results =
                jdbcTemplate.queryForList(sql, id);

        if (results.isEmpty()) {
            return null;
        }

        return results.get(0);
    }

    // UPDATE
    public int updateResource(
            Long id,
            String title,
            String description,
            String ownerName,
            String category
    ) {

        String sql = """
                UPDATE resources
                SET title = ?,
                    description = ?,
                    owner_name = ?,
                    category = ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql,
                title,
                description,
                ownerName,
                category,
                id
        );
    }

    // DELETE
    public int deleteResource(Long id) {

        String sql = """
                UPDATE resources SET active=false, updated_at=current_timestamp
                WHERE id = ?
                """;

        return jdbcTemplate.update(sql, id);
    }

    // FIND OWNER
    public String findOwnerNameByResourceId(Long resourceId) {

        String sql = """
                SELECT owner_name
                FROM resources
                WHERE id = ? AND active AND NOT maintenance
                """;

        List<Map<String, Object>> results =
                jdbcTemplate.queryForList(sql, resourceId);

        if (results.isEmpty()) {
            return null;
        }

        return (String) results.get(0).get("owner_name");
    }
}