-- Non-destructive PostgreSQL bootstrap for CampusMesh.
-- Existing tables and data are preserved.
-- The indexes support the JDBC access patterns below.

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
)@@

CREATE TABLE IF NOT EXISTS resources (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    owner_name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
)@@

CREATE TABLE IF NOT EXISTS resource_requests (
    id BIGSERIAL PRIMARY KEY,
    resource_id BIGINT NOT NULL REFERENCES resources(id),
    requester_name VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (resource_id, requester_name)
)@@

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'resource_requests_status_check'
          AND conrelid = 'resource_requests'::regclass
    ) THEN
        ALTER TABLE resource_requests
            ADD CONSTRAINT resource_requests_status_check
            CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'));
    END IF;
END $$@@

CREATE TABLE IF NOT EXISTS booking_requests (
    id BIGSERIAL PRIMARY KEY,
    requester_name VARCHAR(100) NOT NULL,
    resource_id BIGINT NOT NULL REFERENCES resources(id),
    purpose VARCHAR(255) NOT NULL,
    participant_count INTEGER NOT NULL CHECK (participant_count > 0),
    start_at TIMESTAMP NOT NULL,
    end_at TIMESTAMP NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CHECK (end_at > start_at),

    CHECK (
        status IN (
            'PENDING',
            'APPROVED',
            'CONFIRMED',
            'REJECTED',
            'CANCELLED','COMPLETED'
        )
    )
)@@

CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    message VARCHAR(500) NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
)@@

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT,
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
)@@

CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
)@@

-- ============================================================
-- INDEXES
-- ============================================================

CREATE INDEX IF NOT EXISTS idx_booking_requests_resource_time
    ON booking_requests (resource_id, start_at, end_at)@@

CREATE INDEX IF NOT EXISTS idx_booking_requests_status
    ON booking_requests (status)@@

CREATE INDEX IF NOT EXISTS idx_notifications_user_created
    ON notifications (user_id, created_at DESC)@@

CREATE INDEX IF NOT EXISTS idx_audit_logs_created
    ON audit_logs (created_at DESC)@@

-- ============================================================
-- CONCURRENT BOOKING PROTECTION
-- ============================================================
-- PostgreSQL enforces the same active-booking overlap rule
-- as the service, closing the check-then-insert race when
-- requests arrive concurrently.
--
-- [) means:
-- 10:00-11:00 and 11:00-12:00 are allowed.
--
-- Active statuses:
-- PENDING, APPROVED, CONFIRMED
--
-- REJECTED and CANCELLED bookings do not block new bookings.

CREATE EXTENSION IF NOT EXISTS btree_gist@@

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'booking_requests_active_time_exclusion'
          AND conrelid = 'booking_requests'::regclass
    ) THEN

        ALTER TABLE booking_requests
            ADD CONSTRAINT booking_requests_active_time_exclusion
            EXCLUDE USING gist (
                resource_id WITH =,
                tsrange(start_at, end_at, '[)') WITH &&
            )
            WHERE (
                status IN (
                    'PENDING',
                    'APPROVED',
                    'CONFIRMED'
                )
            );

    END IF;
END $$@@



ALTER TABLE users ADD COLUMN IF NOT EXISTS active boolean NOT NULL DEFAULT true,
 ADD COLUMN IF NOT EXISTS session_version integer NOT NULL DEFAULT 0@@
ALTER TABLE resources ADD COLUMN IF NOT EXISTS active boolean NOT NULL DEFAULT true,
 ADD COLUMN IF NOT EXISTS maintenance boolean NOT NULL DEFAULT false,
 ADD COLUMN IF NOT EXISTS capacity integer CHECK(capacity>0),
 ADD COLUMN IF NOT EXISTS location varchar(150),
 ADD COLUMN IF NOT EXISTS opens time DEFAULT '00:00',
 ADD COLUMN IF NOT EXISTS closes time DEFAULT '24:00',
 ADD COLUMN IF NOT EXISTS updated_at timestamp DEFAULT CURRENT_TIMESTAMP@@
ALTER TABLE booking_requests ADD COLUMN IF NOT EXISTS rejection_reason varchar(500)@@
CREATE INDEX IF NOT EXISTS bookings_by_user ON booking_requests(requester_name,start_at)@@
CREATE TABLE IF NOT EXISTS booking_outbox(event_id uuid PRIMARY KEY,payload text NOT NULL,created_at timestamp DEFAULT CURRENT_TIMESTAMP,sent_at timestamp)@@

-- Additive, repeatable evolution: only the known status checks are replaced.
DO $$
BEGIN
    IF NOT EXISTS (select from pg_constraint where conrelid='booking_requests'::regclass
        and conname='chk_booking_status' and pg_get_constraintdef(oid) like '%COMPLETED%') THEN
        ALTER TABLE booking_requests DROP CONSTRAINT IF EXISTS booking_requests_status_check,
          DROP CONSTRAINT IF EXISTS chk_booking_status,
          ADD CONSTRAINT chk_booking_status CHECK(status in ('PENDING','APPROVED','CONFIRMED','REJECTED','CANCELLED','COMPLETED'));
    END IF;
END $$@@
CREATE TABLE IF NOT EXISTS scheduling_configuration (
 id integer PRIMARY KEY CHECK(id=1), max_hours integer NOT NULL CHECK(max_hours BETWEEN 1 AND 24),
 student_priority integer NOT NULL CHECK(student_priority BETWEEN 0 AND 3),
 faculty_priority integer NOT NULL CHECK(faculty_priority BETWEEN 0 AND 3)
)@@
INSERT INTO scheduling_configuration VALUES(1,12,1,3) ON CONFLICT(id) DO NOTHING@@
CREATE INDEX IF NOT EXISTS outbox_pending ON booking_outbox(created_at) WHERE sent_at IS NULL@@

ALTER TABLE resources ADD COLUMN IF NOT EXISTS maintenance_from timestamp,
 ADD COLUMN IF NOT EXISTS maintenance_until timestamp@@
DO $$
BEGIN
    IF NOT EXISTS (select from pg_constraint where conrelid='resources'::regclass and conname='resource_schedule') THEN
        ALTER TABLE resources ADD CONSTRAINT resource_schedule CHECK(opens<closes and
          ((maintenance_from is null and maintenance_until is null) or
          (maintenance_from is not null and maintenance_until is not null and maintenance_from<maintenance_until))) NOT VALID;
    END IF;
    IF NOT EXISTS (select from pg_constraint where conrelid='booking_requests'::regclass and conname='booking_user') THEN
        ALTER TABLE booking_requests ADD CONSTRAINT booking_user FOREIGN KEY(requester_name) REFERENCES users(username) NOT VALID;
    END IF;
    IF NOT EXISTS (select from pg_constraint where conrelid='resource_requests'::regclass and conname='request_user') THEN
        ALTER TABLE resource_requests ADD CONSTRAINT request_user FOREIGN KEY(requester_name) REFERENCES users(username) NOT VALID;
    END IF;
END $$@@
CREATE INDEX IF NOT EXISTS resource_category_capacity ON resources(category,capacity,id) WHERE active AND NOT maintenance@@
CREATE INDEX IF NOT EXISTS booking_dates ON booking_requests(start_at)@@
CREATE INDEX IF NOT EXISTS access_by_user ON resource_requests(requester_name)@@
