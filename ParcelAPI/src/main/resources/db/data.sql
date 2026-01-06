--liquibase formatted sql

--changeset balint:0002 context:local
--comment: create initial tables for parcel-handler project


-----------------------------------------
-- CLIENTS
-----------------------------------------
INSERT INTO clients (client_name, address, zipcode, city, phone, email, status,created_at, updated_at)
VALUES
    ('Teszt Elek', 'Fő utca 1', '1111', 'Budapest', '06201234567', 'teszt@teszt.hu', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Nagy Anna', 'Kossuth Lajos utca 12', '2222', 'Győr', '06201112222', 'anna@nagy.hu', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Kiss Béla', 'Petőfi tér 8', '3333', 'Pécs', '06303334455', 'bela@kiss.hu', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-----------------------------------------
-- EVENTS
-----------------------------------------
INSERT INTO events (event_name, status, created_at, updated_at)
VALUES
    ( 'Csomag feladva', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Futarnak atadva', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Depoba erkezett', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Kezbesites alatt', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Kezbesitve', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-----------------------------------------
-- PARCELS
-----------------------------------------
INSERT INTO parcels (parcel_number, sender_email, receiver_email, deleted, created_at, updated_at)
VALUES
    ('PCL-001', 'teszt@teszt.hu', 'anna@nagy.hu', false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('PCL-002', 'anna@nagy.hu', 'bela@kiss.hu', false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('PCL-003', 'teszt@teszt.hu', 'bela@kiss.hu', false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-----------------------------------------
-- TRACKINGS
-----------------------------------------
INSERT INTO trackings (parcel_id, event_id, event_date, deleted, created_at, updated_at)
VALUES
    (1, 1, CURRENT_TIMESTAMP, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (1, 2, CURRENT_TIMESTAMP, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 3, CURRENT_TIMESTAMP, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 4, CURRENT_TIMESTAMP, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 5, CURRENT_TIMESTAMP, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
