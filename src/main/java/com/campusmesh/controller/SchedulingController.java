package com.campusmesh.controller;
import com.campusmesh.service.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SchedulingController {
    private final JdbcTemplate db;
    private final SchedulingPolicy policy;
    private final AuditLogService audit;
    public SchedulingController(JdbcTemplate db,SchedulingPolicy policy,AuditLogService audit) {this.db=db;this.policy=policy;this.audit=audit;}
    @GetMapping({"/admin/scheduling","/scheduling"}) public Map<String,Object> get(){return policy.get();}
    public record Configuration(int maxHours,int studentPriority,int facultyPriority){}
    @PutMapping("/admin/scheduling") @Transactional
    public void update(@RequestBody Configuration config,Principal actor){
        if(config.maxHours()<1 || config.maxHours()>24 || config.studentPriority()<0 || config.studentPriority()>3 || config.facultyPriority()<0 || config.facultyPriority()>3)
            throw new IllegalArgumentException("Invalid scheduling configuration");
        db.update("update scheduling_configuration set max_hours=?,student_priority=?,faculty_priority=? where id=1",config.maxHours(),config.studentPriority(),config.facultyPriority());
        audit.record(actor.getName(),"POLICY_UPDATED","SCHEDULING",1L,"Updated duration and role priority ceilings");
    }
}
