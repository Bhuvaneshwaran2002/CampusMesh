package com.campusmesh.service;

import com.campusmesh.repository.BookingRequestRepository;
import com.campusmesh.messaging.KafkaProducerService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class BookingRequestServiceTest {
    private final LocalDateTime start = LocalDateTime.of(2099, 1, 1, 10, 0);
    private final LocalDateTime end = LocalDateTime.of(2099, 1, 1, 12, 0);

    @Test
    void conflictingIntervalIsRejected() {
        BookingRequestRepository repository = mock(BookingRequestRepository.class);
        KafkaProducerService kafkaProducerService = mock(KafkaProducerService.class);
        AuditLogService auditLogService = mock(AuditLogService.class);
        when(repository.resourceExists(1L)).thenReturn(true);
        when(repository.hasConflict(1L, start, end)).thenReturn(true);

        BookingRequestService service = new BookingRequestService(repository, kafkaProducerService, auditLogService);

        assertEquals(-8, service.createBookingRequest("student1", 1L, "Lecture", 20,
                start, end, "NORMAL"));
        verify(repository, never()).createBookingRequest(anyString(), anyLong(), anyString(),
                anyInt(), any(), any(), anyString());
    }

    @Test
    void adjacentIntervalsDoNotOverlap() {
        BookingRequestRepository repository = mock(BookingRequestRepository.class);
        KafkaProducerService kafkaProducerService = mock(KafkaProducerService.class);
        AuditLogService auditLogService = mock(AuditLogService.class);
        LocalDateTime adjacentStart = end;
        LocalDateTime adjacentEnd = end.plusHours(1);
        when(repository.resourceExists(1L)).thenReturn(true);
        when(repository.hasConflict(1L, adjacentStart, adjacentEnd)).thenReturn(false);
        when(repository.insertedId()).thenReturn(23L);
        when(repository.createBookingRequest(anyString(), anyLong(), anyString(), anyInt(), any(), any(), anyString()))
                .thenReturn(1);

        BookingRequestService service = new BookingRequestService(repository, kafkaProducerService, auditLogService);

        assertEquals(1, service.createBookingRequest("student1", 1L, "Lecture", 20,
                adjacentStart, adjacentEnd, "NORMAL"));
        verify(auditLogService).record(eq("student1"), eq("BOOKING_CREATED"),
                eq("BOOKING_REQUEST"), eq(23L), contains("resource 1"));
    }

    @Test
    void databaseExclusionConflictIsReportedAsBookingConflict() {
        BookingRequestRepository repository = mock(BookingRequestRepository.class);
        KafkaProducerService kafkaProducerService = mock(KafkaProducerService.class);
        AuditLogService auditLogService = mock(AuditLogService.class);
        when(repository.resourceExists(1L)).thenReturn(true);
        when(repository.hasConflict(1L, start, end)).thenReturn(false);
        when(repository.createBookingRequest(anyString(), anyLong(), anyString(), anyInt(), any(), any(), anyString()))
                .thenThrow(new DataIntegrityViolationException("active booking overlaps"));

        BookingRequestService service = new BookingRequestService(repository, kafkaProducerService, auditLogService);

        assertEquals(-8, service.createBookingRequest("student1", 1L, "Lecture", 20,
                start, end, "NORMAL"));
    }

    @Test
    void availabilityIsExplicitlyFalseForOverlappingConfirmedInterval() {
        BookingRequestRepository repository = mock(BookingRequestRepository.class);
        when(repository.resourceExists(1L)).thenReturn(true);
        when(repository.hasConflict(1L, start, end)).thenReturn(true);

        BookingRequestService service = new BookingRequestService(
                repository, mock(KafkaProducerService.class), mock(AuditLogService.class));

        assertEquals(false, service.findResourceAvailability(1L, start, end).available());
    }

    @Test
    void availabilityIsExplicitlyTrueForAdjacentInterval() {
        BookingRequestRepository repository = mock(BookingRequestRepository.class);
        LocalDateTime adjacentStart = end;
        LocalDateTime adjacentEnd = end.plusHours(1);
        when(repository.resourceExists(1L)).thenReturn(true);
        when(repository.hasConflict(1L, adjacentStart, adjacentEnd)).thenReturn(false);

        BookingRequestService service = new BookingRequestService(
                repository, mock(KafkaProducerService.class), mock(AuditLogService.class));

        assertEquals(true, service.findResourceAvailability(1L, adjacentStart, adjacentEnd).available());
    }

    @Test
    void rejectsInvalidWindowsBeforeSlotSearch() {
        var repo=mock(BookingRequestRepository.class);
        var service=new BookingRequestService(repo,mock(KafkaProducerService.class),mock(AuditLogService.class));
        for(var until:java.util.List.of(start,start.minusMinutes(1),start.plusHours(12).plusMinutes(1))){
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                ()->service.slots(1L,start,until,10));
        }
        verifyNoInteractions(repo);
    }

    @Test
    void maintenanceReasonHasPrecedenceOverOccupancy() {
        var repo=mock(BookingRequestRepository.class);
        when(repo.resourceExists(2L)).thenReturn(true);
        when(repo.restriction(2L,start,end,5)).thenReturn("Maintenance");
        var service=new BookingRequestService(repo,mock(KafkaProducerService.class),mock(AuditLogService.class));
        var result=service.findResourceAvailability(2L,start,end,5);
        assertEquals(false,result.available());
        assertEquals("Maintenance",result.reason());
        verify(repo,never()).hasConflict(anyLong(),any(),any());
    }

    @Test
    void cannotCompleteAnUpcomingBookingOrApproveDuringMaintenance(){
        var repo=mock(BookingRequestRepository.class);
        var service=new BookingRequestService(repo,mock(KafkaProducerService.class),mock(AuditLogService.class));
        when(repo.findById(1L)).thenReturn(java.util.Map.of("status","APPROVED","end_at",end.toString()));
        assertEquals(-2,service.updateBookingRequestStatus(1L,"COMPLETED"));
        when(repo.findById(2L)).thenReturn(java.util.Map.of("status","PENDING","start_at",start.toString(),
            "end_at",end.toString(),"resource_id",1L,"participant_count",4));
        when(repo.restricted(1L,start,end,4)).thenReturn(true);
        assertEquals(-10,service.updateBookingRequestStatus(2L,"APPROVED"));
        verify(repo,never()).updateStatus(anyLong(),any(),any(),any());
    }
}
