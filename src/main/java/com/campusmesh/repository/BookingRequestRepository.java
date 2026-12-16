package com.campusmesh.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public class BookingRequestRepository {

    private final JdbcTemplate jdbcTemplate;

    public BookingRequestRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // =========================================================
    // CREATE BOOKING REQUEST
    // =========================================================
    public int createBookingRequest(
            String requesterName,
            Long resourceId,
            String purpose,
            int participantCount,
            LocalDateTime startAt,
            LocalDateTime endAt,
            String priority) {

        String sql = """
                INSERT INTO booking_requests
                (
                    requester_name,
                    resource_id,
                    purpose,
                    participant_count,
                    start_at,
                    end_at,
                    priority
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                requesterName,
                resourceId,
                purpose,
                participantCount,
                Timestamp.valueOf(startAt),
                Timestamp.valueOf(endAt),
                priority
        );
    }

    // =========================================================
    // GET ALL BOOKING REQUESTS
    // =========================================================
    // Same JDBC connection and transaction as the preceding insert.
    public Long insertedId(){
        return jdbcTemplate.queryForObject("select currval(pg_get_serial_sequence('booking_requests','id'))",Long.class);
    }

    public List<Map<String, Object>> findAll() {

        String sql = """
                SELECT
                    id,
                    requester_name,
                    resource_id,
                    purpose,
                    participant_count,
                    to_char(start_at,'YYYY-MM-DD"T"HH24:MI:SS') as start_at,
                    to_char(end_at,'YYYY-MM-DD"T"HH24:MI:SS') as end_at,
                    priority,
                    status, rejection_reason,
                    created_at,
                    updated_at
                FROM booking_requests
                ORDER BY id
                """;

        return jdbcTemplate.queryForList(sql);
    }

    public List<Map<String, Object>> findByRequester(String requesterName) {
        String sql = """
                SELECT id, requester_name, resource_id, purpose, participant_count,
                       to_char(start_at,'YYYY-MM-DD"T"HH24:MI:SS') as start_at,
                       to_char(end_at,'YYYY-MM-DD"T"HH24:MI:SS') as end_at,
                       priority, status, rejection_reason, created_at, updated_at
                FROM booking_requests
                WHERE requester_name = ?
                ORDER BY id DESC
                """;
        return jdbcTemplate.queryForList(sql, requesterName);
    }

    // =========================================================
    // GET BOOKING REQUEST BY ID
    // =========================================================
    public Map<String, Object> findById(Long id) {

        String sql = """
                SELECT
                    id,
                    requester_name,
                    resource_id,
                    purpose,
                    participant_count,
                    to_char(start_at,'YYYY-MM-DD"T"HH24:MI:SS') as start_at,
                    to_char(end_at,'YYYY-MM-DD"T"HH24:MI:SS') as end_at,
                    priority,
                    status, rejection_reason,
                    created_at,
                    updated_at
                FROM booking_requests
                WHERE id = ?
                """;

        List<Map<String, Object>> results =
                jdbcTemplate.queryForList(sql, id);

        if (results.isEmpty()) {
            return null;
        }

        return results.get(0);
    }

    // =========================================================
    // CHECK RESOURCE EXISTS
    // =========================================================
    public void lockResource(Long id){
        jdbcTemplate.queryForList("select id from resources where id=? for update",id);
    }

    public String restriction(Long id, LocalDateTime start, LocalDateTime end, int size){
        return jdbcTemplate.queryForObject("""
            select case when not active then 'This resource is inactive.'
              when maintenance or (maintenance_from < ? and maintenance_until > ?) then 'Maintenance blocks this interval.'
              when capacity < ? then 'The group exceeds resource capacity.'
              when ? < ?::date + opens or ? > ?::date + closes then 'Outside daily operating hours.'
              end from resources where id=?
            """,String.class,end,start,size,start,start,end,start,id);
    }

    public List<Map<String,Object>> schedule(java.time.LocalDate day){
        return jdbcTemplate.queryForList("""
          select b.id,b.resource_id,r.title resource_title,
            to_char(b.start_at,'YYYY-MM-DD"T"HH24:MI:SS') start_at,
            to_char(b.end_at,'YYYY-MM-DD"T"HH24:MI:SS') end_at,b.status
          from booking_requests b join resources r on r.id=b.resource_id
          where b.start_at<? and b.end_at>? and b.status in ('PENDING','APPROVED','CONFIRMED')
          order by b.start_at,b.id
          """,day.plusDays(1),day);
    }

    public boolean resourceExists(Long resourceId) {

        String sql = """
                SELECT COUNT(*)
                FROM resources
                WHERE id = ?
                """;

        Integer count = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                resourceId
        );

        return count != null && count > 0;
    }

    // =========================================================
    // CHECK BOOKING CONFLICT
    // =========================================================
    public boolean hasConflict(
            Long resourceId,
            LocalDateTime startAt,
            LocalDateTime endAt) {

        String sql = """
                SELECT COUNT(*)
                FROM booking_requests
                WHERE resource_id = ?
                  AND status IN ('PENDING', 'APPROVED', 'CONFIRMED')
                  AND start_at < ?
                  AND end_at > ?
                """;

        Integer count = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                resourceId,
                Timestamp.valueOf(endAt),
                Timestamp.valueOf(startAt)
        );

        return count != null && count > 0;
    }

    // =========================================================
    // FIND AVAILABLE ALTERNATIVE RESOURCES
    // =========================================================
    public List<Map<String, Object>> findAlternativeResources(
            Long resourceId,
            LocalDateTime startAt,
            LocalDateTime endAt) {

        String sql = """
                SELECT
                    r.id,
                    r.title,
                    r.description, r.capacity,
                    r.owner_name,
                    r.category
                FROM resources r
                JOIN resources requested
                    ON requested.id = ?
                WHERE (r.maintenance_from is null or r.maintenance_from>=? or r.maintenance_until<=?) AND r.id <> requested.id AND r.active AND NOT r.maintenance AND r.category=requested.category AND ? >= ?::date+r.opens AND ? <= ?::date+r.closes
                  AND NOT EXISTS (
                      SELECT 1
                      FROM booking_requests b
                      WHERE b.resource_id = r.id
                        AND b.status IN ('PENDING', 'APPROVED', 'CONFIRMED')
                        AND b.start_at < ?
                        AND b.end_at > ?
                  )
                ORDER BY r.capacity nulls last, r.id
                """;

        return jdbcTemplate.queryForList(
                sql,
                resourceId,endAt,startAt,startAt,startAt,endAt,startAt,
                Timestamp.valueOf(endAt),
                Timestamp.valueOf(startAt)
        );
    }

    // =========================================================
    // UPDATE BOOKING REQUEST STATUS
    // =========================================================
    public boolean restricted(Long id,LocalDateTime start,LocalDateTime end,int size) {
        return restriction(id,start,end,size)!=null;
    }

    public List<Map<String,Object>> slots(Long id,LocalDateTime start,LocalDateTime end,int size){
        return jdbcTemplate.queryForList("""
            select to_char(s,'YYYY-MM-DD"T"HH24:MI:SS') as start_at,to_char(s+cast(? as interval),'YYYY-MM-DD"T"HH24:MI:SS') as end_at from resources r
            cross join generate_series(?::timestamp+interval '15 minutes',?::timestamp+interval '7 days',interval '15 minutes') s
            where r.id=? and r.active and not r.maintenance and (r.capacity is null or r.capacity>=?)
            and (r.maintenance_from is null or r.maintenance_until<=s or r.maintenance_from>=s+cast(? as interval))
            and s>=s::date+r.opens and s+cast(? as interval)<=s::date+r.closes
            and not exists(select 1 from booking_requests b where b.resource_id=r.id and b.status in ('PENDING','APPROVED','CONFIRMED')
                and b.start_at<s+cast(? as interval) and b.end_at>s)
            order by s limit 5
            """,java.time.Duration.between(start,end).toString(),start,start,id,size,java.time.Duration.between(start,end).toString(),
            java.time.Duration.between(start,end).toString(),java.time.Duration.between(start,end).toString());
    }

    public int updateStatus(Long id, String status,String previous,String reason) {

        String sql = """
                UPDATE booking_requests
                SET status = ?, rejection_reason = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = ?
                """;

        return jdbcTemplate.update(
                sql,
                status, reason, id, previous
        );
    }

    // =========================================================
    // GET CONFIRMED BOOKINGS
    // =========================================================
    public List<Map<String, Object>> findConfirmedBookings() {

        String sql = """
                SELECT
                    b.id,
                    b.resource_id,
                    r.title AS resource_title,
                    to_char(b.start_at,'YYYY-MM-DD"T"HH24:MI:SS') as start_at,
                    to_char(b.end_at,'YYYY-MM-DD"T"HH24:MI:SS') as end_at,
                    b.status
                FROM booking_requests b
                JOIN resources r
                    ON r.id = b.resource_id
                WHERE b.status = 'CONFIRMED'
                ORDER BY b.start_at
                """;

        return jdbcTemplate.queryForList(sql);
    }

    // =========================================================
    // UTILIZATION REPORT
    // =========================================================
    public List<Map<String, Object>> getUtilizationReport() {

        String sql = """
                SELECT
                    r.id AS resource_id,
                    r.title AS resource_title,
                    r.category,
                    COUNT(b.id) AS confirmed_booking_count
                FROM resources r
                LEFT JOIN booking_requests b
                    ON b.resource_id = r.id
                    AND b.status = 'CONFIRMED'
                GROUP BY
                    r.id,
                    r.title,
                    r.category
                ORDER BY
                    confirmed_booking_count DESC,
                    r.id
                """;

        return jdbcTemplate.queryForList(sql);
    }

    // =========================================================
    // RESOURCE AVAILABILITY
    // =========================================================
    public List<Map<String, Object>> simulateBooking(
            Long resourceId,
            LocalDateTime startAt,
            LocalDateTime endAt) {

        String sql = """
                SELECT
                    r.id,
                    r.title,
                    r.description,
                    r.owner_name,
                    r.category,
                    CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM booking_requests b
                            WHERE b.resource_id = r.id
                              AND b.status IN ('PENDING', 'APPROVED', 'CONFIRMED')
                              AND b.start_at < ?
                              AND b.end_at > ?
                        )
                        THEN 'AVAILABLE'
                        ELSE 'CONFLICT'
                    END AS simulation_status
                FROM resources r
                WHERE r.id = ?
                """;

        return jdbcTemplate.queryForList(
                sql,
                Timestamp.valueOf(endAt),
                Timestamp.valueOf(startAt),
                resourceId
        );
    }
}

