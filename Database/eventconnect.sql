-- ============================================================
-- EventConnect — PostgreSQL Schema for Supabase
-- Run this in the Supabase SQL Editor to initialise your schema.
-- Alternatively, let Spring Boot's DDL-auto=update generate it.
-- ============================================================

-- Extensions
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================
-- USERS
-- ============================================================
CREATE TABLE IF NOT EXISTS users (
    id          BIGSERIAL PRIMARY KEY,
    email       VARCHAR(255) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(50)  NOT NULL,
    is_enabled  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ============================================================
-- ATTENDEE PROFILES
-- ============================================================
CREATE TABLE IF NOT EXISTS attendee_profile (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    first_name        VARCHAR(100),
    last_name         VARCHAR(100),
    phone             VARCHAR(20),
    profile_image_url TEXT,
    created_at        TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ============================================================
-- ORGANIZER PROFILES
-- ============================================================
CREATE TABLE IF NOT EXISTS organizer (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_name   VARCHAR(255),
    bio                 TEXT,
    profile_image_url   TEXT,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ============================================================
-- CATEGORIES
-- ============================================================
CREATE TABLE IF NOT EXISTS category (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(100) NOT NULL UNIQUE,
    category_img TEXT,
    created_at   TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ============================================================
-- VENUES
-- ============================================================
CREATE TABLE IF NOT EXISTS venue (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    address     TEXT,
    city        VARCHAR(100),
    capacity    INT,
    venue_img   TEXT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ============================================================
-- EVENTS
-- ============================================================
CREATE TABLE IF NOT EXISTS event (
    id               BIGSERIAL PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    event_img        VARCHAR(255) NOT NULL,
    description      TEXT,
    organizer_id     BIGINT REFERENCES organizer(id),
    category_id      BIGINT REFERENCES category(id),
    venue_id         BIGINT REFERENCES venue(id),
    banner_image_url VARCHAR(255) NOT NULL,
    start_date_time  TIMESTAMP    NOT NULL,
    end_date_time    TIMESTAMP    NOT NULL,
    status           VARCHAR(50)  NOT NULL DEFAULT 'UPCOMING',
    ticket_limit     BIGINT,
    base_price       NUMERIC(19,2),
    created_at       TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ============================================================
-- TICKETS
-- ============================================================
CREATE TABLE IF NOT EXISTS ticket (
    id            BIGSERIAL PRIMARY KEY,
    event_id      BIGINT        NOT NULL REFERENCES event(id),
    name          VARCHAR(255)  NOT NULL,
    price         NUMERIC(19,2) NOT NULL,
    total_seats   INT           NOT NULL,
    booked_seats  INT           NOT NULL DEFAULT 0,
    ticket_type   VARCHAR(50),
    status        VARCHAR(50)   NOT NULL DEFAULT 'AVAILABLE',
    created_at    TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- ============================================================
-- BOOKINGS
-- ============================================================
CREATE TABLE IF NOT EXISTS booking (
    id                  BIGSERIAL PRIMARY KEY,
    attendee_profile_id BIGINT        NOT NULL REFERENCES attendee_profile(id),
    ticket_id           BIGINT        NOT NULL REFERENCES ticket(id),
    event_id            BIGINT        NOT NULL REFERENCES event(id),
    quantity            INT           NOT NULL,
    total_amount        NUMERIC(19,2) NOT NULL,
    vat_amount          NUMERIC(19,2),
    status              VARCHAR(50)   NOT NULL DEFAULT 'PENDING',
    qr_code_url         TEXT,
    created_at          TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- ============================================================
-- PAYMENTS
-- ============================================================
CREATE TABLE IF NOT EXISTS payment (
    id              BIGSERIAL PRIMARY KEY,
    booking_id      BIGINT        NOT NULL REFERENCES booking(id),
    amount          NUMERIC(19,2) NOT NULL,
    status          VARCHAR(50)   NOT NULL DEFAULT 'PENDING',
    payment_method  VARCHAR(50),
    transaction_id  TEXT,
    raw_response    TEXT,
    created_at      TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- ============================================================
-- REFUNDS
-- ============================================================
CREATE TABLE IF NOT EXISTS refund (
    id             BIGSERIAL PRIMARY KEY,
    payment_id     BIGINT        NOT NULL REFERENCES payment(id),
    booking_id     BIGINT        NOT NULL REFERENCES booking(id),
    refund_amount  NUMERIC(19,2) NOT NULL,
    status         VARCHAR(50)   NOT NULL DEFAULT 'PENDING',
    reason         TEXT,
    created_at     TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- ============================================================
-- NOTIFICATIONS
-- ============================================================
CREATE TABLE IF NOT EXISTS notification (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title       VARCHAR(255) NOT NULL,
    message     TEXT         NOT NULL,
    is_read     BOOLEAN      NOT NULL DEFAULT FALSE,
    type        VARCHAR(50),
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ============================================================
-- Indexes for common query patterns
-- ============================================================
CREATE INDEX IF NOT EXISTS idx_event_status        ON event(status);
CREATE INDEX IF NOT EXISTS idx_event_organizer      ON event(organizer_id);
CREATE INDEX IF NOT EXISTS idx_booking_attendee     ON booking(attendee_profile_id);
CREATE INDEX IF NOT EXISTS idx_booking_event        ON booking(event_id);
CREATE INDEX IF NOT EXISTS idx_payment_booking      ON payment(booking_id);
CREATE INDEX IF NOT EXISTS idx_notification_user    ON notification(user_id);
CREATE INDEX IF NOT EXISTS idx_ticket_event         ON ticket(event_id);