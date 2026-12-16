package com.campusmesh.controller;

import com.campusmesh.service.BookingRequestService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class BookingRequestControllerTest {

    @Test
    void studentCanCancelOnlyTheirOwnBooking() {
        BookingRequestService service = mock(BookingRequestService.class);
        BookingRequestController controller = new BookingRequestController(service);
        Authentication student = authentication("student-a", "ROLE_STUDENT");
        when(service.isOwnedBy(7L, "student-a")).thenReturn(true);
        when(service.updateBookingRequestStatus(7L, "CANCELLED")).thenReturn(1);

        assertEquals(200, controller.updateBookingRequestStatus(7L, "CANCELLED", student)
                .getStatusCode().value());

        when(service.isOwnedBy(8L, "student-a")).thenReturn(false);
        assertEquals(403, controller.updateBookingRequestStatus(8L, "CANCELLED", student)
                .getStatusCode().value());
        assertEquals(403, controller.updateBookingRequestStatus(7L, "APPROVED", student)
                .getStatusCode().value());
        verify(service, never()).updateBookingRequestStatus(8L, "CANCELLED");
        verify(service, never()).updateBookingRequestStatus(7L, "APPROVED");
    }

    @Test
    void facultyCanOnlyCancelTheirOwnBooking() {
        BookingRequestService service = mock(BookingRequestService.class);
        BookingRequestController controller = new BookingRequestController(service);
        when(service.isOwnedBy(7L, "faculty-a")).thenReturn(true);
        when(service.updateBookingRequestStatus(7L, "CANCELLED")).thenReturn(1);

        assertEquals(200, controller.updateBookingRequestStatus(7L, "CANCELLED",
                authentication("faculty-a", "ROLE_FACULTY")).getStatusCode().value());
        assertEquals(403, controller.updateBookingRequestStatus(7L, "APPROVED",
                authentication("faculty-a", "ROLE_FACULTY")).getStatusCode().value());
        verify(service, never()).updateBookingRequestStatus(7L, "APPROVED");
    }

    @Test
    void bookingListsAreScopedToNonAdminIdentity() {
        BookingRequestService service = mock(BookingRequestService.class);
        BookingRequestController controller = new BookingRequestController(service);

        controller.getAllBookingRequests(authentication("faculty-a", "ROLE_FACULTY"));
        verify(service).getBookingRequestsForUser("faculty-a");
        verify(service, never()).getAllBookingRequests();

        controller.getAllBookingRequests(authentication("admin", "ROLE_ADMIN"));
        verify(service).getAllBookingRequests();
    }

    @Test
    void facultyCannotChangeOrReadAnotherUsersBooking() {
        BookingRequestService service = mock(BookingRequestService.class);
        BookingRequestController controller = new BookingRequestController(service);
        var faculty = authentication("faculty-a", "ROLE_FACULTY");
        when(service.isOwnedBy(9L, "faculty-a")).thenReturn(false);
        when(service.getBookingRequestById(9L))
                .thenReturn(Map.of("id", 9L, "requester_name", "student-b"));

        assertEquals(403, controller.updateBookingRequestStatus(9L, "APPROVED", faculty)
                .getStatusCode().value());
        assertEquals(404, controller.getBookingRequestById(9L, faculty).getStatusCode().value());
        verify(service, never()).updateBookingRequestStatus(9L, "APPROVED");
    }

    @Test
    void bookingRequesterIsAlwaysAuthenticatedUser() {
        BookingRequestService service = mock(BookingRequestService.class);
        BookingRequestController controller = new BookingRequestController(service);
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime end = start.plusHours(1);
        when(service.createBookingRequest(anyString(), eq(1L), anyString(), anyInt(), any(), any(), anyString()))
                .thenReturn(1);

        controller.createBookingRequest(1L, "Lecture", 20, start, end, "NORMAL",
                authentication("student-a", "ROLE_STUDENT"));

        verify(service).createBookingRequest("student-a", 1L, "Lecture", 20, start, end, "NORMAL");
    }

    private Authentication authentication(String username, String role) {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(username);
        doReturn(List.of(new SimpleGrantedAuthority(role)))
                .when(authentication).getAuthorities();
        return authentication;
    }
}
