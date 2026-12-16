package com.campusmesh.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class SchedulingPolicy {
    private final JdbcTemplate db;
    public SchedulingPolicy(JdbcTemplate db) { this.db=db; }
    public Map<String,Object> get() { return db.queryForMap("select max_hours,student_priority,faculty_priority from scheduling_configuration where id=1"); }
    public int maxHours() { return ((Number)get().get("max_hours")).intValue(); }
    public boolean permits(String priority, String role) {
        int rank=rank(priority);
        var policy=get();
        return rank>=0 && rank<=(role.equals("ADMIN")?3:((Number)policy.get(role.equals("FACULTY")?"faculty_priority":"student_priority")).intValue());
    }
    private int rank(String value) { return java.util.List.of("LOW","NORMAL","HIGH","ACADEMIC_HIGH").indexOf(value); }
}
