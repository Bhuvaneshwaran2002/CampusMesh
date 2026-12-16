package com.campusmesh.service;

import com.campusmesh.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import com.campusmesh.security.JwtService;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public boolean hasAdministrator(){return userRepository.hasAdministrator();}

    public int createUser(
            String username,
            String password,
            String fullName,
            String role) {

        if (username == null || username.isBlank()) {
            return -1;
        }

        if (password == null || password.isBlank()) {
            return -2;
        }

        if (fullName == null || fullName.isBlank()) {
            return -3;
        }

        if (role == null || role.isBlank()) {
            role = "STUDENT";
        }

        if (!role.equals("STUDENT")
                && !role.equals("FACULTY")
                && !role.equals("ADMIN")) {
            return -4;
        }

        if (password.length()<12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) return -2;
        if (!username.equals(username.trim()) || username.length()>100 || fullName.length()>150) return -1;
        return userRepository.createUser(
                username,
                passwordEncoder.encode(password),
                fullName,
                role
        );
    }

    public Map<String, Object> login(
            String username,
            String password) {

        if (username == null || username.isBlank()) {
            return null;
        }

        if (password == null || password.isBlank()) {
            return null;
        }

        Map<String, Object> user =
                userRepository.findByUsername(username);

        if (user == null) {
            return null;
        }

        if (Boolean.FALSE.equals(user.remove("active"))) return null;
        Number version=(Number)user.remove("session_version");
        String storedPassword = (String) user.get("password");

        if (!passwordEncoder.matches(password, storedPassword)) {
            return null;
        }

        user.remove("password");

        String token = version!=null ? jwtService.generateToken(username,(String)user.get("role"),version.intValue()) : jwtService.generateToken(
                (String) user.get("username"),
                (String) user.get("role")
        );

        user.put("token", token);

        return user;
    }

    public boolean hasRole(
            String username,
            String requiredRole) {

        Map<String, Object> user =
                userRepository.findByUsername(username);

        if (user == null) {
            return false;
        }

        String actualRole = (String) user.get("role");

        return requiredRole.equals(actualRole);
    }

    public Long findUserId(String username) {
        return userRepository.findIdByUsername(username);
    }

    // GET USER DETAILS BY USERNAME
    public Map<String, Object> findUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
}