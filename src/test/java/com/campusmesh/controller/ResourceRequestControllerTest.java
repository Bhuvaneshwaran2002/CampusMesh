package com.campusmesh.controller;

import com.campusmesh.service.ResourceRequestService;
import com.campusmesh.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ResourceRequestControllerTest {

    @Test
    void studentCannotApproveOrCancelAnotherUsersRequest() {
        ResourceRequestService requestService = mock(ResourceRequestService.class);
        UserService userService = mock(UserService.class);
        ResourceRequestController controller = new ResourceRequestController(requestService, userService, mock(com.campusmesh.service.AuditLogService.class), mock(com.campusmesh.messaging.KafkaProducerService.class));
        Authentication student = authentication("student-a", "ROLE_STUDENT");
        when(userService.findUserId("student-a")).thenReturn(1L);
        when(requestService.getRequestById(9L)).thenReturn(Map.of("requester_name", "student-b"));

        assertEquals(403, controller.updateStatus(9L, "APPROVED", student).getStatusCode().value());
        assertEquals(403, controller.updateStatus(9L, "CANCELLED", student).getStatusCode().value());
        verify(requestService, never()).updateStatus(anyLong(), anyString());
    }

    @Test
    void facultyCannotReviewOrCancelAnotherUsersResourceRequest() {
        ResourceRequestService requestService = mock(ResourceRequestService.class);
        UserService userService = mock(UserService.class);
        ResourceRequestController controller = new ResourceRequestController(requestService, userService, mock(com.campusmesh.service.AuditLogService.class), mock(com.campusmesh.messaging.KafkaProducerService.class));
        Authentication faculty = authentication("faculty-a", "ROLE_FACULTY");
        when(userService.findUserId("faculty-a")).thenReturn(4L);
        when(requestService.getRequestById(9L)).thenReturn(Map.of("requester_name", "student-b"));

        assertEquals(403, controller.updateStatus(9L, "APPROVED", faculty).getStatusCode().value());
        assertEquals(403, controller.updateStatus(9L, "CANCELLED", faculty).getStatusCode().value());
        verify(requestService, never()).updateStatus(anyLong(), anyString());
    }

    @Test
    void resourceRequestUsesAuthenticatedIdentity() {
        ResourceRequestService requestService = mock(ResourceRequestService.class);
        UserService userService = mock(UserService.class);
        ResourceRequestController controller = new ResourceRequestController(requestService, userService, mock(com.campusmesh.service.AuditLogService.class), mock(com.campusmesh.messaging.KafkaProducerService.class));
        when(userService.findUserByUsername("student-a"))
                .thenReturn(Map.of("full_name", "Student A"));
        when(requestService.createRequest(3L, "student-a", "Student A")).thenReturn(1);

        assertEquals(200, controller.createRequest(3L, authentication("student-a", "ROLE_STUDENT"))
                .getStatusCode().value());
        verify(requestService).createRequest(3L, "student-a", "Student A");
    }

    private Authentication authentication(String username, String role) {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(username);
        doReturn(List.of(new SimpleGrantedAuthority(role)))
                .when(authentication).getAuthorities();
        return authentication;
    }
}
