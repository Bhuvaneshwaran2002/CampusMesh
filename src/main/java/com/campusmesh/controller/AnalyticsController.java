package com.campusmesh.controller;

import java.time.LocalDate;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsController {
    private final JdbcTemplate db;
    public AnalyticsController(JdbcTemplate db) { this.db = db; }

    @GetMapping
    public Map<String, Object> analytics(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        if (to.isBefore(from) || to.isAfter(from.plusYears(5)))
            throw new IllegalArgumentException("Choose a date range of at most five years");
        var start = from.atStartOfDay();
        var end = to.plusDays(1).atStartOfDay();
        return Map.of(
            "totals", db.queryForMap("""
                select (select count(*) from users) users,
                  (select count(*) from resources) resources,
                  (select count(*) from resources r where active and not maintenance and localtime>=opens and localtime<closes
                   and (maintenance_from is null or localtimestamp<maintenance_from or localtimestamp>=maintenance_until)
                   and not exists(select from booking_requests b where b.resource_id=r.id and b.start_at<=localtimestamp and b.end_at>localtimestamp and b.status in ('PENDING','APPROVED','CONFIRMED'))) available_resources,
                  count(*) bookings, count(*) filter(where status='PENDING') pending,
                  count(*) filter(where status in ('APPROVED','CONFIRMED')) approved,
                  count(*) filter(where status='REJECTED') rejected,
                  count(*) filter(where status='COMPLETED') completed,
                  (select count(*) from audit_logs where action='BOOKING_CONFLICT' and created_at>=? and created_at<?) conflicts
                from booking_requests where start_at>=? and start_at<?
                """, start, end, start, end),
            "trends", db.queryForList("""
                select start_at::date::text as "day",count(*) bookings from booking_requests
                where start_at>=? and start_at<? group by start_at::date order by start_at::date
                """, start, end),
            "utilization", db.queryForList("""
                select r.id resource_id,r.title resource_title,count(b.id) booking_count,
                  coalesce(sum(extract(epoch from (least(b.end_at,?::timestamp)-greatest(b.start_at,?::timestamp)))/3600),0) hours
                from resources r left join booking_requests b on b.resource_id=r.id
                  and b.status in ('APPROVED','CONFIRMED','COMPLETED') and b.start_at<? and b.end_at>?
                group by r.id,r.title order by hours desc,r.id
                """, end, start, end, start));
    }
}
