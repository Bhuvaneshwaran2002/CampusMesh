package com.campusmesh.service;

import com.campusmesh.repository.UserRepository;
import com.campusmesh.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {

    @Test
    void loginWithCorrectPasswordShouldReturnUser() {

        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = mock(JwtService.class);

        UserService userService =
                new UserService(
                        userRepository,
                        passwordEncoder,
                        jwtService
                );

        String hashedPassword =
                passwordEncoder.encode("pass123");

        Map<String, Object> user = new java.util.HashMap<>();

        user.put("id", 1L);
        user.put("username", "student1");
        user.put("password", hashedPassword);
        user.put("full_name", "Test Student");
        user.put("role", "STUDENT");

        when(userRepository.findByUsername("student1"))
                .thenReturn(user);

        when(jwtService.generateToken(
                "student1",
                "STUDENT"
        )).thenReturn("test-jwt-token");

        Map<String, Object> result =
                userService.login(
                        "student1",
                        "pass123"
                );

        assertNotNull(result);
        assertEquals("student1", result.get("username"));
        assertEquals("STUDENT", result.get("role"));
        assertEquals(
                "test-jwt-token",
                result.get("token")
        );

        assertFalse(result.containsKey("password"));
    }
    @Test
    void loginWithWrongPasswordShouldReturnNull() {

        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = mock(JwtService.class);

        UserService userService =
                new UserService(
                        userRepository,
                        passwordEncoder,
                        jwtService
                );

        String hashedPassword =
                passwordEncoder.encode("pass123");

        Map<String, Object> user = new java.util.HashMap<>();

        user.put("id", 1L);
        user.put("username", "student1");
        user.put("password", hashedPassword);
        user.put("full_name", "Test Student");
        user.put("role", "STUDENT");

        when(userRepository.findByUsername("student1"))
                .thenReturn(user);

        Map<String, Object> result =
                userService.login(
                        "student1",
                        "wrongpassword"
                );

        assertNull(result);
    }
    @Test
    void loginWithNonExistingUserShouldReturnNull() {

        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = mock(JwtService.class);

        UserService userService =
                new UserService(
                        userRepository,
                        passwordEncoder,
                        jwtService
                );

        when(userRepository.findByUsername("unknownUser"))
                .thenReturn(null);

        Map<String, Object> result =
                userService.login(
                        "unknownUser",
                        "pass123"
                );

        assertNull(result);
    }
    @Test
    void createUserWithInvalidRoleShouldReturnError() {

        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = mock(JwtService.class);

        UserService userService =
                new UserService(
                        userRepository,
                        passwordEncoder,
                        jwtService
                );

        int result = userService.createUser(
                "testuser",
                "pass123",
                "Test User",
                "INVALID_ROLE"
        );

        assertEquals(-4, result);

        verify(userRepository, never()).createUser(
                anyString(),
                anyString(),
                anyString(),
                anyString()
        );
    }
}