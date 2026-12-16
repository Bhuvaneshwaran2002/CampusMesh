package com.campusmesh.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;
import java.util.Map;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean hasAdministrator(){
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject("select exists(select from users where role='ADMIN')", Boolean.class));
    }

    public int createUser(
            String username,
            String password,
            String fullName,
            String role) {

        String sql = """
            INSERT INTO users
            (
                username,
                password,
                full_name,
                role
            )
            VALUES (?, ?, ?, ?)
            """;

        try {
            return jdbcTemplate.update(
                    sql,
                    username,
                    password,
                    fullName,
                    role
            );
        } catch (DataIntegrityViolationException e) {
            return -5;
        }
    }
    public Map<String, Object> findByUsername(String username) {

        String sql = """
            SELECT
                id,
                username,
                password,
                full_name,
                role, active, session_version,
                created_at
            FROM users
            WHERE username = ?
            """;

        List<Map<String, Object>> results =
                jdbcTemplate.queryForList(sql, username);

        if (results.isEmpty()) {
            return null;
        }

        return results.get(0);
    }

    public boolean current(String name,String role,int version) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
            "select exists(select 1 from users where username=? and role=? and active and session_version=?)",
            Boolean.class,name,role,version));
    }

    public Long findIdByUsername(String username) {
        String sql = "SELECT id FROM users WHERE username = ?";
        List<Long> results = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getLong("id"), username);
        return results.isEmpty() ? null : results.get(0);
    }
}
