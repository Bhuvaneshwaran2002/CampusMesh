package com.campusmesh.service;

import com.campusmesh.repository.BookingRequestRepository;
import com.campusmesh.messaging.BookingEvent;
import com.campusmesh.messaging.KafkaProducerService;
import com.campusmesh.dto.AvailabilityResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class BookingRequestService {

    private final BookingRequestRepository bookingRequestRepository;
    private final KafkaProducerService kafkaProducerService;
    private final AuditLogService auditLogService;
    @org.springframework.beans.factory.annotation.Autowired(required=false)
    private SchedulingPolicy policy;
    private int maximumHours() { return policy == null ? 12 : policy.maxHours(); }

    public BookingRequestService(
            BookingRequestRepository bookingRequestRepository,
            KafkaProducerService kafkaProducerService,
            AuditLogService auditLogService) {

        this.bookingRequestRepository = bookingRequestRepository;
        this.kafkaProducerService = kafkaProducerService;
        this.auditLogService = auditLogService;
    }

    // =========================================================
    // CREATE BOOKING REQUEST
    // =========================================================
    @org.springframework.transaction.annotation.Transactional
    public int createBookingRequest(
            String requesterName,
            Long resourceId,
            String purpose,
            int participantCount,
            LocalDateTime startAt,
            LocalDateTime endAt,
            String priority) {

        // -------------------------
        // Requester validation
        // -------------------------
        if (requesterName == null || requesterName.trim().isEmpty()) {
            return -4;
        }

        requesterName = requesterName.trim();

        if (requesterName.length() > 100) {
            return -6;
        }

        // -------------------------
        // Resource validation
        // -------------------------
        if (resourceId == null || resourceId <= 0) {
            return 0;
        }

        if (!bookingRequestRepository.resourceExists(resourceId)) {
            return 0;
        }

        // -------------------------
        // Purpose validation
        // -------------------------
        if (purpose == null || purpose.trim().isEmpty()) {
            return -5;
        }

        purpose = purpose.trim();

        if (purpose.length() > 255) {
            return -7;
        }

        // -------------------------
        // Participant validation
        // -------------------------
        if (participantCount <= 0) {
            return -1;
        }

        // -------------------------
        // Date/time validation
        // -------------------------
        if (startAt == null || endAt == null) {
            return -2;
        }

        if (!endAt.isAfter(startAt)) {
            return -2;
        }

        // -------------------------
        // Institutional booking limits
        if(startAt.isBefore(LocalDateTime.now()) || endAt.isAfter(startAt.plusHours(maximumHours()))) return -9;
        bookingRequestRepository.lockResource(resourceId);
        if(bookingRequestRepository.restricted(resourceId,startAt,endAt,participantCount)) return -10;
        // Priority validation
        // -------------------------
        if (priority == null || priority.trim().isEmpty()) {
            priority = "NORMAL";
        } else {
            priority = priority.trim().toUpperCase();
        }

        if (!priority.equals("LOW")
                && !priority.equals("NORMAL")
                && !priority.equals("HIGH")
                && !priority.equals("ACADEMIC_HIGH")) {
            return -3;
        }

        var authentication=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if(policy!=null && authentication!=null) {
            String role=authentication.getAuthorities().stream().map(a->a.getAuthority().replace("ROLE_", "")).findFirst().orElse("STUDENT");
            if(!policy.permits(priority,role)) return -3;
        }

        // -------------------------
        // Conflict validation
        // -------------------------
        if (bookingRequestRepository.hasConflict(
                resourceId,
                startAt,
                endAt)) {

            auditLogService.record(requesterName,"BOOKING_CONFLICT","RESOURCE",resourceId,"Overlap "+startAt+" to "+endAt);
            kafkaProducerService.sendBookingEvent(new BookingEvent("BOOKING_CONFLICT",null,requesterName,resourceId));
            return -8;
        }

        // -------------------------
        // Create booking
        // -------------------------
        int created;

        try {

            created = bookingRequestRepository.createBookingRequest(
                    requesterName,
                    resourceId,
                    purpose,
                    participantCount,
                    startAt,
                    endAt,
                    priority
            );

        } catch (DataIntegrityViolationException exception) {

            /*
             * PostgreSQL exclusion constraint can reject
             * simultaneous overlapping booking requests.
             */
            if(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())
                org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return -8;
        }

        // -------------------------
        // Post-create events
        // -------------------------
        if (created == 1) {
            Long bookingId=bookingRequestRepository.insertedId();

            kafkaProducerService.sendBookingEvent(
                    new BookingEvent(
                            "BOOKING_CREATED",
                            bookingId,
                            requesterName,
                            resourceId
                    )
            );

            auditLogService.record(
                    requesterName,
                    "BOOKING_CREATED",
                    "BOOKING_REQUEST",
                    bookingId,
                    "Created booking request for resource " + resourceId
            );
        }

        return created;
    }

    // =========================================================
    // FIND ALTERNATIVE RESOURCES
    // =========================================================
    public List<Map<String, Object>> findAlternativeResources(
            Long resourceId,
            LocalDateTime startAt,
            LocalDateTime endAt) {

        if (resourceId == null || startAt == null || endAt == null) {
            return List.of();
        }

        if (!endAt.isAfter(startAt)) {
            return List.of();
        }

        if(startAt.isBefore(LocalDateTime.now()) || endAt.isAfter(startAt.plusHours(maximumHours())))
            throw new IllegalArgumentException();
        return bookingRequestRepository.findAlternativeResources(
                resourceId,
                startAt,
                endAt
        );
    }

    // =========================================================
    // FIND CONFIRMED BOOKINGS
    // =========================================================
    public List<Map<String, Object>> findConfirmedBookings() {

        return bookingRequestRepository.findConfirmedBookings();
    }

    // =========================================================
    // UTILIZATION REPORT
    // =========================================================
    public List<Map<String, Object>> getUtilizationReport() {

        return bookingRequestRepository.getUtilizationReport();
    }

    // =========================================================
    // RESOURCE AVAILABILITY
    // =========================================================
    public AvailabilityResponse findResourceAvailability(
            Long resourceId,
            LocalDateTime startAt,
            LocalDateTime endAt) {

        return findResourceAvailability(resourceId,startAt,endAt,1);
    }
    public AvailabilityResponse findResourceAvailability(Long resourceId,LocalDateTime startAt,LocalDateTime endAt,int size){
        if (resourceId == null || startAt == null || endAt == null || size<1 || startAt.isBefore(LocalDateTime.now()) || endAt.isAfter(startAt.plusHours(maximumHours()))) {
            throw new IllegalArgumentException("A resource and valid time interval are required");
        }

        if (!endAt.isAfter(startAt)) {
            throw new IllegalArgumentException("End time must be after start time");
        }

        if (!bookingRequestRepository.resourceExists(resourceId)) {
            return null;
        }

        String reason=bookingRequestRepository.restriction(resourceId,startAt,endAt,size);
        if(reason==null && bookingRequestRepository.hasConflict(resourceId,startAt,endAt))
            reason="Another pending or approved reservation overlaps this time.";
        return new AvailabilityResponse(resourceId,reason==null,reason);
    }

    // =========================================================
    // SIMULATE BOOKING
    // =========================================================
    public List<Map<String, Object>> simulateBooking(
            Long resourceId,
            LocalDateTime startAt,
            LocalDateTime endAt) {

        if (resourceId == null || startAt == null || endAt == null) {
            return List.of();
        }

        if (!endAt.isAfter(startAt)) {
            return List.of();
        }

        var availability=findResourceAvailability(resourceId,startAt,endAt);
        if(availability==null) return List.of();
        var result=bookingRequestRepository.simulateBooking(resourceId,startAt,endAt);
        if(!availability.available()) result.forEach(row->row.put("simulation_status","CONFLICT"));
        return result;
    }

    // =========================================================
    // GET ALL BOOKING REQUESTS
    // =========================================================
    public List<Map<String, Object>> getAllBookingRequests() {

        return bookingRequestRepository.findAll();
    }

    public List<Map<String, Object>> getBookingRequestsForUser(String username) {
        if (username == null || username.isBlank()) {
            return List.of();
        }
        return bookingRequestRepository.findByRequester(username);
    }

    // =========================================================
    // GET BOOKING REQUEST BY ID
    // =========================================================
    public Map<String, Object> getBookingRequestById(Long id) {

        if (id == null || id <= 0) {
            return null;
        }

        return bookingRequestRepository.findById(id);
    }

    // =========================================================
    // UPDATE BOOKING REQUEST STATUS
    // =========================================================
    public List<Map<String,Object>> schedule(java.time.LocalDate day){
        return bookingRequestRepository.schedule(day);
    }
    public List<Map<String,Object>> slots(Long id,LocalDateTime start,LocalDateTime end,int size){
        if(id==null || start==null || end==null || size<1 || !end.isAfter(start) || end.isAfter(start.plusHours(maximumHours())) || start.isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Select a future interval up to 12 hours");
        return bookingRequestRepository.slots(id,start,end,size);
    }
    @org.springframework.transaction.annotation.Transactional
    public int updateBookingRequestStatus(Long id,String status,String reason,String actor){
        return transition(id,status,reason,actor);
    }
    @org.springframework.transaction.annotation.Transactional
    public int updateBookingRequestStatus(
            Long id,
            String status) {

        var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return transition(id,status,null,auth==null?null:auth.getName());
    }
    private int transition(Long id,String status,String reason,String actor){
        if (id == null || id <= 0) {
            return -1;
        }

        if (status == null || status.trim().isEmpty()) {
            return -1;
        }

        status = status.trim().toUpperCase();

        if (!List.of("APPROVED", "CONFIRMED", "REJECTED", "CANCELLED", "COMPLETED")
                .contains(status)) {
            return -1;
        }

        // Check booking request exists
        Map<String, Object> bookingRequest =
                bookingRequestRepository.findById(id);

        if (bookingRequest == null) {
            return 0;
        }

        String currentStatus =
                String.valueOf(bookingRequest.get("status"));

        // Check valid lifecycle transition
        if (!isValidTransition(currentStatus, status)) {
            return -2;
        }
        if ("REJECTED".equals(status) && (reason==null || reason.isBlank() || reason.length()>500)) return -1;
        Object startValue=bookingRequest.get("start_at"), endValue=bookingRequest.get("end_at");
        if ("CANCELLED".equals(status) && startValue!=null && !localTime(startValue).isAfter(LocalDateTime.now())) return -2;
        if ("COMPLETED".equals(status) && (endValue==null || localTime(endValue).isAfter(LocalDateTime.now()))) return -2;

        if ("APPROVED".equals(status) || "CONFIRMED".equals(status)) {
            Long resource=((Number)bookingRequest.get("resource_id")).longValue();
            bookingRequestRepository.lockResource(resource);
            if (!localTime(startValue).isAfter(LocalDateTime.now()) ||
                bookingRequestRepository.restricted(resource,localTime(startValue),localTime(endValue),
                    ((Number)bookingRequest.get("participant_count")).intValue())) return -10;
        }
        int updated =
                bookingRequestRepository.updateStatus(id,status,currentStatus,reason);

        if (updated == 1) {

            String requesterName =
                    (String) bookingRequest.get("requester_name");

            Long resourceId =
                    ((Number) bookingRequest
                            .get("resource_id"))
                            .longValue();

            // Kafka event
            kafkaProducerService.sendBookingEvent(
                    new BookingEvent(
                            "BOOKING_" + status,
                            id,
                            requesterName,
                            resourceId
                    )
            );

            // Audit log
            auditLogService.record(
                    actor,
                    "BOOKING_" + status,
                    "BOOKING_REQUEST",
                    id,
                    "Booking request status changed from "
                            + currentStatus
                            + " to "
                            + status
            );
        }

        return updated==0?-2:updated;
    }

    public boolean isOwnedBy(Long bookingId, String username) {
        if (bookingId == null || username == null || username.isBlank()) {
            return false;
        }
        Map<String, Object> bookingRequest = bookingRequestRepository.findById(bookingId);
        return bookingRequest != null
                && username.equals(bookingRequest.get("requester_name"));
    }

    // =========================================================
    // BOOKING STATUS TRANSITION VALIDATION
    // =========================================================
    private boolean isValidTransition(
            String currentStatus,
            String nextStatus) {

        if (currentStatus == null || nextStatus == null) {
            return false;
        }

        currentStatus = currentStatus.trim().toUpperCase();
        nextStatus = nextStatus.trim().toUpperCase();

        return switch (currentStatus) {

            case "PENDING" ->
                    nextStatus.equals("APPROVED")
                            || nextStatus.equals("REJECTED")
                            || nextStatus.equals("CANCELLED");

            case "APPROVED" ->
                    nextStatus.equals("CONFIRMED")
                            || nextStatus.equals("COMPLETED")
                            || nextStatus.equals("CANCELLED");

            case "CONFIRMED" ->
                    nextStatus.equals("CANCELLED") || nextStatus.equals("COMPLETED");

            case "REJECTED", "CANCELLED" ->
                    false;

            default ->
                    false;
        };
    }
    private LocalDateTime localTime(Object value) {
        return value instanceof java.sql.Timestamp t ? t.toLocalDateTime() : LocalDateTime.parse(value.toString());
    }
}
