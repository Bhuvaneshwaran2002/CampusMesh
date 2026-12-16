package com.campusmesh.controller;

import com.campusmesh.service.UserService;
import com.campusmesh.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;
    @MockitoBean com.campusmesh.service.AuditLogService audit;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void loginWithCorrectCredentialsShouldReturnToken()
            throws Exception {

        when(userService.login("student1", "pass123"))
                .thenReturn(Map.of("id", 1L, "username", "student1", "role", "STUDENT", "token", "test-token"));

        mockMvc.perform(
                        post("/api/users/login")
                                .param("username", "student1")
                                .param("password", "pass123")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }
}
