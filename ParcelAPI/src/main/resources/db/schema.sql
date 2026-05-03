CREATE TABLE IF NOT EXISTS clients (
    id BIGSERIAL PRIMARY KEY,
    client_name VARCHAR(200) NOT NULL,
    address VARCHAR(255),
    zipcode VARCHAR(20),
    city VARCHAR(100),
    phone VARCHAR(30),
    email VARCHAR(255) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'CLIENT',
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS events (
    id BIGSERIAL PRIMARY KEY,
    event_name VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS apms (
    id BIGSERIAL PRIMARY KEY,
    apm_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(255) NOT NULL,
    zipcode VARCHAR(20),
    city VARCHAR(100) NOT NULL,
    capacity INTEGER NOT NULL,
    current_load INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS parcels (
    id BIGSERIAL PRIMARY KEY,
    parcel_number VARCHAR(50) NOT NULL UNIQUE,
    sender_email VARCHAR(255) NOT NULL,
    receiver_email VARCHAR(255) NOT NULL,
    target_apm_id BIGINT,
    current_status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
    weight NUMERIC(10, 2) NOT NULL DEFAULT 0.10,
    size_category VARCHAR(20) NOT NULL DEFAULT 'SMALL',
    pickup_code VARCHAR(20),
    pickup_deadline TIMESTAMP,
    delivered_to_apm_at TIMESTAMP,
    picked_up_at TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_parcel_sender FOREIGN KEY (sender_email) REFERENCES clients(email),
    CONSTRAINT fk_parcel_receiver FOREIGN KEY (receiver_email) REFERENCES clients(email),
    CONSTRAINT fk_parcel_target_apm FOREIGN KEY (target_apm_id) REFERENCES apms(id)
);

CREATE TABLE IF NOT EXISTS trackings (
    id BIGSERIAL PRIMARY KEY,
    parcel_id BIGINT NOT NULL,
    event_id BIGINT,
    apm_id BIGINT,
    event_type VARCHAR(50) NOT NULL DEFAULT 'STATUS_CHANGED',
    event_description VARCHAR(255) NOT NULL DEFAULT 'Tracking event',
    created_by VARCHAR(100) NOT NULL DEFAULT 'system',
    event_date TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_tracking_parcel FOREIGN KEY (parcel_id) REFERENCES parcels(id),
    CONSTRAINT fk_tracking_event FOREIGN KEY (event_id) REFERENCES events(id),
    CONSTRAINT fk_tracking_apm FOREIGN KEY (apm_id) REFERENCES apms(id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    client_id BIGINT NOT NULL,
    parcel_id BIGINT,
    channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP',
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    sent_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_notification_client FOREIGN KEY (client_id) REFERENCES clients(id),
    CONSTRAINT fk_notification_parcel FOREIGN KEY (parcel_id) REFERENCES parcels(id)
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by VARCHAR(100) NOT NULL,
    details TEXT NOT NULL,
    created_at TIMESTAMP
);

ALTER TABLE clients ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'CLIENT';

ALTER TABLE apms ADD COLUMN IF NOT EXISTS current_load INTEGER NOT NULL DEFAULT 0;

ALTER TABLE parcels ADD COLUMN IF NOT EXISTS target_apm_id BIGINT;
ALTER TABLE parcels ADD COLUMN IF NOT EXISTS current_status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED';
ALTER TABLE parcels ADD COLUMN IF NOT EXISTS weight NUMERIC(10, 2) NOT NULL DEFAULT 0.10;
ALTER TABLE parcels ADD COLUMN IF NOT EXISTS size_category VARCHAR(20) NOT NULL DEFAULT 'SMALL';
ALTER TABLE parcels ADD COLUMN IF NOT EXISTS pickup_code VARCHAR(20);
ALTER TABLE parcels ADD COLUMN IF NOT EXISTS pickup_deadline TIMESTAMP;
ALTER TABLE parcels ADD COLUMN IF NOT EXISTS delivered_to_apm_at TIMESTAMP;
ALTER TABLE parcels ADD COLUMN IF NOT EXISTS picked_up_at TIMESTAMP;

ALTER TABLE trackings ADD COLUMN IF NOT EXISTS apm_id BIGINT;
ALTER TABLE trackings ADD COLUMN IF NOT EXISTS event_type VARCHAR(50) NOT NULL DEFAULT 'STATUS_CHANGED';
ALTER TABLE trackings ADD COLUMN IF NOT EXISTS event_description VARCHAR(255) NOT NULL DEFAULT 'Tracking event';
ALTER TABLE trackings ADD COLUMN IF NOT EXISTS created_by VARCHAR(100) NOT NULL DEFAULT 'system';

ALTER TABLE notifications ADD COLUMN IF NOT EXISTS channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP';
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS sent_at TIMESTAMP;
