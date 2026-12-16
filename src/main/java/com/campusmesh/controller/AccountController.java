package com.campusmesh.controller;
import com.campusmesh.service.AuditLogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api")
@Transactional
public class AccountController {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final AuditLogService audit;
    public AccountController(JdbcTemplate db,PasswordEncoder encoder,AuditLogService audit){
        this.db=db; this.encoder=encoder; this.audit=audit;
    }
    @GetMapping("/admin/users")
    public List<Map<String,Object>> users(){
        return db.queryForList("select id,username,full_name,role,active from users order by username");
    }
    @PutMapping("/admin/users/{id}")
    public void change(@PathVariable long id,@RequestParam String role,@RequestParam boolean active,Principal actor){
        if(!Set.of("ADMIN","FACULTY","STUDENT").contains(role)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if(db.update("update users set role=?,active=?,session_version=session_version+1 where id=? and username<>?",role,active,id,actor.getName())!=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        audit.record(actor.getName(),"ACCOUNT_UPDATED","USER",id,role+" active="+active);
    }
    @PutMapping("/me")
    public void profile(@RequestParam String fullName,Principal actor){
        if(fullName.isBlank() || fullName.length()>150) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        db.update("update users set full_name=? where username=?",fullName.trim(),actor.getName());
        audit.record(actor.getName(),"PROFILE_UPDATED","USER",null,"Updated name");
    }
    @PutMapping("/me/password")
    public void password(@RequestParam String currentPassword,@RequestParam String newPassword,Principal actor){
        String hash=db.queryForObject("select password from users where username=? for update",String.class,actor.getName());
        if(!encoder.matches(currentPassword,hash)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if(newPassword.length()<12 || newPassword.isBlank() || newPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        db.update("update users set password=?,session_version=session_version+1 where username=?",encoder.encode(newPassword),actor.getName());
        audit.record(actor.getName(),"PASSWORD_CHANGED","USER",null,"Sessions revoked");
    }
    @GetMapping("/me/unread")
    public long unread(Principal actor){
        return db.queryForObject("select count(*) from notifications n join users u on u.id=n.user_id where u.username=? and not n.is_read",Long.class,actor.getName());
    }
    @PostMapping("/me/logout")
    public void logout(Principal actor){
        audit.record(actor.getName(),"LOGOUT","SESSION",null,"Sessions revoked");
        db.update("update users set session_version=session_version+1 where username=?",actor.getName());
    }
    @PutMapping("/me/read-all")
    public void read(Principal actor){
        db.update("update notifications set is_read=true where user_id=(select id from users where username=?)",actor.getName());
    }
}