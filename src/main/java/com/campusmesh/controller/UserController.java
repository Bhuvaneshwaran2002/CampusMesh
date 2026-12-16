package com.campusmesh.controller;

import com.campusmesh.service.UserService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    private final com.campusmesh.service.AuditLogService audit;
    public UserController(UserService userService, com.campusmesh.service.AuditLogService audit) {
        this.audit = audit;
        this.userService = userService;
    }

    // Public self-registration - STUDENT only
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    @PostMapping
    public ResponseEntity<?> createUser(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String fullName,
            @RequestParam(defaultValue = "STUDENT") String role) {

        int result = userService.createUser(
                username,
                password,
                fullName,
                "STUDENT"
        );

        if (result == 1) {
            audit.record(username,"REGISTERED","USER",userService.findUserId(username),"Student registration");
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "success", true,
                            "message", "User created successfully"
                    ));
        }

        if (result == -1) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Username is required"
                    ));
        }

        if (result == -2) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Use at least 12 characters and at most 72 bytes"
                    ));
        }

        if (result == -3) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Full name is required"
                    ));
        }

        if (result == -4) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Invalid user role"
                    ));
        }

        if (result == -5) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "success", false,
                            "message", "Username already exists"
                    ));
        }

        return ResponseEntity.internalServerError()
                .body(Map.of(
                        "success", false,
                        "message", "Failed to create user"
                ));
    }

    // ADMIN-only user creation
    @PostMapping("/admin-create")
    public ResponseEntity<?> createUserByAdmin(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String fullName,
            @RequestParam String role, java.security.Principal actor) {

        int result = userService.createUser(
                username,
                password,
                fullName,
                role
        );

        if (result == 1) {
            audit.record(actor.getName(),"ACCOUNT_CREATED","USER",userService.findUserId(username),role);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "success", true,
                            "message", "User created successfully"
                    ));
        }

        if (result == -1) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Username is required"
                    ));
        }

        if (result == -2) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Use at least 12 characters and at most 72 bytes"
                    ));
        }

        if (result == -3) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Full name is required"
                    ));
        }

        if (result == -4) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", "Invalid user role"
                    ));
        }

        if (result == -5) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "success", false,
                            "message", "Username already exists"
                    ));
        }

        return ResponseEntity.internalServerError()
                .body(Map.of(
                        "success", false,
                        "message", "Failed to create user"
                ));
    }

    private final Map<String,Integer> attempts=new java.util.HashMap<>();
    private long minute;
    private synchronized boolean limited(String name) {
        long now=System.currentTimeMillis()/60000;
        if(now!=minute){attempts.clear();minute=now;}
        return attempts.size()>=10000 || attempts.merge(name,1,Integer::sum)>10;
    }
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestParam String username,
            @RequestParam String password) {

        if(username.length()>100 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) return ResponseEntity.badRequest().build();
        if(limited(username)) return ResponseEntity.status(429).body(Map.of("message","Try again in a minute"));
        Map<String, Object> user =
                userService.login(username, password);

        audit.record(username,user==null?"LOGIN_FAILED":"LOGIN_SUCCESS","SESSION",null,user==null?"Denied":"Authenticated");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "success", false,
                            "message", "Invalid username or password"
                    ));
        }

        return ResponseEntity.ok(user);
    }
}