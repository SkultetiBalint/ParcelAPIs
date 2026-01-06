DROP TABLE IF EXISTS trackings;
DROP TABLE IF EXISTS parcels;
DROP TABLE IF EXISTS events;
DROP TABLE IF EXISTS clients;

--liquibase formatted sql

--changeset balint:0001 context:prod
--comment: create initial tables for parcel-handler project

-- =====================
-- CLIENTS
-- =====================
CREATE TABLE clients (
                         id BIGINT AUTO_INCREMENT PRIMARY KEY,
                         client_name VARCHAR(200) NOT NULL,
                         address VARCHAR(255),
                         zipcode VARCHAR(20),
                         city VARCHAR(100),
                         phone VARCHAR(30),
                         email VARCHAR(255) NOT NULL UNIQUE,
                         status VARCHAR(20) NOT NULL,
                         created_at TIMESTAMP,
                         updated_at TIMESTAMP
);

-- =====================
-- EVENTS
-- =====================
CREATE TABLE events (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        event_name VARCHAR(100) NOT NULL UNIQUE,
                        status VARCHAR(20) NOT NULL,
                        created_at TIMESTAMP,
                        updated_at TIMESTAMP
);

-- =====================
-- PARCELS
-- =====================
CREATE TABLE parcels (
                         id BIGINT AUTO_INCREMENT PRIMARY KEY,
                         parcel_number VARCHAR(50) NOT NULL UNIQUE,

                         sender_email VARCHAR(255) NOT NULL,
                         receiver_email VARCHAR(255) NOT NULL,

                         deleted BOOLEAN NOT NULL DEFAULT FALSE,

                         created_at TIMESTAMP,
                         updated_at TIMESTAMP,

                         CONSTRAINT fk_parcel_sender
                             FOREIGN KEY (sender_email) REFERENCES clients(email),

                         CONSTRAINT fk_parcel_receiver
                             FOREIGN KEY (receiver_email) REFERENCES clients(email)
);

-- =====================
-- TRACKINGS
-- =====================
CREATE TABLE trackings (
                           id BIGINT AUTO_INCREMENT PRIMARY KEY,

                           parcel_id BIGINT NOT NULL,
                           event_id BIGINT NOT NULL,

                           event_date TIMESTAMP,
                           deleted BOOLEAN NOT NULL DEFAULT FALSE,

                           created_at TIMESTAMP,
                           updated_at TIMESTAMP,

                           CONSTRAINT fk_tracking_parcel
                               FOREIGN KEY (parcel_id) REFERENCES parcels(id),

                           CONSTRAINT fk_tracking_event
                               FOREIGN KEY (event_id) REFERENCES events(id)
);
