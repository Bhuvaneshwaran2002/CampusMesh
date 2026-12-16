package com.campusmesh.controller;

import com.campusmesh.security.JwtService;
import com.campusmesh.service.AuditLogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.jwt.secret=integration-test-jwt-secret-with-more-than-32-bytes")
class AuditLogSecurityIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean com.campusmesh.repository.UserRepository users;

    @Test
    void auditLogsRejectMissingAndStudentTokensButAcceptAdminToken() throws Exception {
        when(users.current("student","STUDENT",0)).thenReturn(true);
        when(users.current("admin","ADMIN",0)).thenReturn(true);
        when(auditLogService.findAll()).thenReturn(List.of(Map.of("action", "TEST")));

        mockMvc.perform(get("/api/audit-logs"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + jwtService.generateToken("student", "STUDENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + jwtService.generateToken("admin", "ADMIN")))
                .andExpect(status().isOk());
    }
}
