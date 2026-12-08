-- EVMap Normalized Relational Database Schema (MySQL 8.0+ / 9.x)
USE evmap_db;

CREATE TABLE IF NOT EXISTS roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(30) NOT NULL,
    description VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    role_id BIGINT NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_users_role ON users (role_id);
CREATE INDEX idx_users_status ON users (status);

CREATE TABLE IF NOT EXISTS station_operators (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    website VARCHAR(255),
    support_phone VARCHAR(30),
    support_email VARCHAR(160),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_station_operators_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS external_data_sources (
    id BIGINT NOT NULL AUTO_INCREMENT,
    source_code VARCHAR(40) NOT NULL,
    name VARCHAR(120) NOT NULL,
    base_url VARCHAR(255),
    attribution_text VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_external_sources_code UNIQUE (source_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS charging_stations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    station_name VARCHAR(200) NOT NULL,
    operator_id BIGINT,
    operator_name VARCHAR(150),
    owner_id BIGINT,
    address VARCHAR(350) NOT NULL,
    area VARCHAR(120),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20),
    country VARCHAR(80) NOT NULL DEFAULT 'India',
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    description VARCHAR(1000),
    contact_phone VARCHAR(30),
    contact_email VARCHAR(160),
    opening_time TIME,
    closing_time TIME,
    is_24x7 BOOLEAN NOT NULL DEFAULT FALSE,
    operational_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(500),
    reservation_supported BOOLEAN NOT NULL DEFAULT FALSE,
    source_type VARCHAR(40) NOT NULL DEFAULT 'OWNER',
    external_source_id BIGINT,
    external_station_id VARCHAR(100),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_station_source_ext UNIQUE (source_type, external_station_id),
    CONSTRAINT fk_stations_operator FOREIGN KEY (operator_id) REFERENCES station_operators (id) ON DELETE SET NULL,
    CONSTRAINT fk_stations_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_stations_ext_source FOREIGN KEY (external_source_id) REFERENCES external_data_sources (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_stations_geo ON charging_stations (latitude, longitude);
CREATE INDEX idx_stations_city_state ON charging_stations (city, state);
CREATE INDEX idx_stations_postal ON charging_stations (postal_code);
CREATE INDEX idx_stations_verification ON charging_stations (verification_status, operational_status);
CREATE INDEX idx_stations_owner ON charging_stations (owner_id);

CREATE TABLE IF NOT EXISTS station_images (
    id BIGINT NOT NULL AUTO_INCREMENT,
    station_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    caption VARCHAR(255),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    uploaded_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_station_images_station FOREIGN KEY (station_id) REFERENCES charging_stations (id) ON DELETE CASCADE,
    CONSTRAINT fk_station_images_user FOREIGN KEY (uploaded_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS station_operating_hours (
    id BIGINT NOT NULL AUTO_INCREMENT,
    station_id BIGINT NOT NULL,
    day_of_week VARCHAR(15) NOT NULL,
    open_time TIME,
    close_time TIME,
    is_closed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_operating_hours_day UNIQUE (station_id, day_of_week),
    CONSTRAINT fk_operating_hours_station FOREIGN KEY (station_id) REFERENCES charging_stations (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS charging_connectors (
    id BIGINT NOT NULL AUTO_INCREMENT,
    station_id BIGINT NOT NULL,
    connector_type VARCHAR(60) NOT NULL,
    charging_type VARCHAR(20) NOT NULL,
    power_kw DECIMAL(7, 2) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    price_per_kwh DECIMAL(10, 2),
    reservation_supported BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_connectors_station FOREIGN KEY (station_id) REFERENCES charging_stations (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_connectors_station ON charging_connectors (station_id);
CREATE INDEX idx_connectors_type_speed ON charging_connectors (connector_type, charging_type, power_kw);

CREATE TABLE IF NOT EXISTS connector_availability (
    id BIGINT NOT NULL AUTO_INCREMENT,
    connector_id BIGINT NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'UNKNOWN',
    available_units INT NOT NULL DEFAULT 0,
    data_source VARCHAR(40) NOT NULL DEFAULT 'SYSTEM',
    is_simulated BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by BIGINT,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_availability_connector UNIQUE (connector_id),
    CONSTRAINT fk_availability_connector FOREIGN KEY (connector_id) REFERENCES charging_connectors (id) ON DELETE CASCADE,
    CONSTRAINT fk_availability_user FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_availability_status ON connector_availability (status);

CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_reference VARCHAR(40) NOT NULL,
    user_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    connector_id BIGINT NOT NULL,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    duration_minutes INT NOT NULL,
    estimated_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    booking_status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
    notes VARCHAR(500),
    cancelled_at TIMESTAMP NULL,
    cancellation_reason VARCHAR(300),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_bookings_ref UNIQUE (booking_reference),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_bookings_station FOREIGN KEY (station_id) REFERENCES charging_stations (id),
    CONSTRAINT fk_bookings_connector FOREIGN KEY (connector_id) REFERENCES charging_connectors (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_bookings_user ON bookings (user_id, created_at);
CREATE INDEX idx_bookings_connector_window ON bookings (connector_id, start_time, end_time, booking_status);
CREATE INDEX idx_bookings_station ON bookings (station_id, booking_status);

CREATE TABLE IF NOT EXISTS booking_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    transaction_ref VARCHAR(60) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    payment_method VARCHAR(40) NOT NULL DEFAULT 'DEMO_UPI',
    payment_status VARCHAR(25) NOT NULL DEFAULT 'DEMO_PAID',
    is_demo_payment BOOLEAN NOT NULL DEFAULT TRUE,
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_tx_ref UNIQUE (transaction_ref),
    CONSTRAINT fk_tx_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS favourite_stations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_fav_user_station UNIQUE (user_id, station_id),
    CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_fav_station FOREIGN KEY (station_id) REFERENCES charging_stations (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    rating INT NOT NULL,
    review_text VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_review_user_station UNIQUE (user_id, station_id),
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_reviews_station FOREIGN KEY (station_id) REFERENCES charging_stations (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_reviews_station ON reviews (station_id, created_at);

CREATE TABLE IF NOT EXISTS complaints (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    complaint_type VARCHAR(60) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'OPEN',
    admin_notes VARCHAR(500),
    resolved_by BIGINT,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_complaints_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_complaints_station FOREIGN KEY (station_id) REFERENCES charging_stations (id) ON DELETE CASCADE,
    CONSTRAINT fk_complaints_resolver FOREIGN KEY (resolved_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_complaints_status ON complaints (status, created_at);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500) NOT NULL,
    notification_type VARCHAR(30) NOT NULL DEFAULT 'INFO',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS station_sync_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    source_id BIGINT,
    source_code VARCHAR(40) NOT NULL,
    target_state VARCHAR(100),
    target_city VARCHAR(100),
    sync_mode VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    status VARCHAR(25) NOT NULL,
    fetched_count INT NOT NULL DEFAULT 0,
    imported_count INT NOT NULL DEFAULT 0,
    updated_count INT NOT NULL DEFAULT 0,
    skipped_count INT NOT NULL DEFAULT 0,
    failed_count INT NOT NULL DEFAULT 0,
    error_message VARCHAR(2000),
    triggered_by BIGINT,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sync_source FOREIGN KEY (source_id) REFERENCES external_data_sources (id) ON DELETE SET NULL,
    CONSTRAINT fk_sync_user FOREIGN KEY (triggered_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_sync_logs_started ON station_sync_logs (started_at);
