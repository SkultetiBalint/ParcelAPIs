-- =====================================================================
--  V1 - ParcelAPI kezdeti séma
--  A séma egyetlen forrása a Flyway. A Hibernate csak validál
--  (spring.jpa.hibernate.ddl-auto=validate).
--  Az oszlophosszak megegyeznek a DTO-k validációs korlátaival.
-- =====================================================================

-- ---------------------------------------------------------------------
--  Ügyfelek (feladók és címzettek)
-- ---------------------------------------------------------------------
CREATE TABLE clients (
    id          BIGSERIAL    PRIMARY KEY,
    client_name VARCHAR(200) NOT NULL,
    address     VARCHAR(255),
    zipcode     VARCHAR(20),
    city        VARCHAR(120),
    phone       VARCHAR(30),
    email       VARCHAR(255) NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uq_clients_email UNIQUE (email),
    CONSTRAINT ck_clients_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- ---------------------------------------------------------------------
--  Bejelentkezési fiókok. A CLIENT szerepkörű fiók egy ügyfélhez tartozik.
-- ---------------------------------------------------------------------
CREATE TABLE app_users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    client_id     BIGINT,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uq_app_users_username UNIQUE (username),
    CONSTRAINT uq_app_users_client UNIQUE (client_id),
    CONSTRAINT fk_app_users_client FOREIGN KEY (client_id) REFERENCES clients (id),
    CONSTRAINT ck_app_users_role CHECK (role IN ('ADMIN', 'OPERATOR', 'CLIENT')),
    CONSTRAINT ck_app_users_client_role CHECK (
        (role = 'CLIENT' AND client_id IS NOT NULL) OR (role <> 'CLIENT' AND client_id IS NULL)
    )
);

-- ---------------------------------------------------------------------
--  Csomagautomaták
-- ---------------------------------------------------------------------
CREATE TABLE apms (
    id           BIGSERIAL    PRIMARY KEY,
    apm_code     VARCHAR(50)  NOT NULL,
    name         VARCHAR(200) NOT NULL,
    address      VARCHAR(255) NOT NULL,
    zipcode      VARCHAR(20),
    city         VARCHAR(120) NOT NULL,
    capacity     INTEGER      NOT NULL,
    current_load INTEGER      NOT NULL DEFAULT 0,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    version      BIGINT       NOT NULL DEFAULT 0,
    created_at   TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uq_apms_code UNIQUE (apm_code),
    CONSTRAINT ck_apms_capacity CHECK (capacity > 0),
    CONSTRAINT ck_apms_load CHECK (current_load >= 0 AND current_load <= capacity)
);

-- ---------------------------------------------------------------------
--  Csomagok. A feladó és a címzett e-mail címen keresztül kapcsolódik
--  (ADR-0008), ezért az ügyfél e-mail címe nem módosítható.
-- ---------------------------------------------------------------------
CREATE TABLE parcels (
    id                  BIGSERIAL     PRIMARY KEY,
    parcel_number       VARCHAR(50)   NOT NULL,
    sender_email        VARCHAR(255)  NOT NULL,
    receiver_email      VARCHAR(255)  NOT NULL,
    target_apm_id       BIGINT        NOT NULL,
    current_status      VARCHAR(30)   NOT NULL DEFAULT 'REGISTERED',
    weight              NUMERIC(10, 2) NOT NULL,
    size_category       VARCHAR(20)   NOT NULL,
    pickup_code         VARCHAR(20),
    pickup_deadline     TIMESTAMP,
    delivered_to_apm_at TIMESTAMP,
    picked_up_at        TIMESTAMP,
    deleted             BOOLEAN       NOT NULL DEFAULT FALSE,
    version             BIGINT        NOT NULL DEFAULT 0,
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT uq_parcels_number UNIQUE (parcel_number),
    CONSTRAINT fk_parcels_sender FOREIGN KEY (sender_email) REFERENCES clients (email),
    CONSTRAINT fk_parcels_receiver FOREIGN KEY (receiver_email) REFERENCES clients (email),
    CONSTRAINT fk_parcels_target_apm FOREIGN KEY (target_apm_id) REFERENCES apms (id),
    CONSTRAINT ck_parcels_status CHECK (current_status IN
        ('REGISTERED', 'IN_TRANSIT', 'AT_DEPOT', 'READY_FOR_PICKUP', 'PICKED_UP', 'EXPIRED', 'RETURNED')),
    CONSTRAINT ck_parcels_size CHECK (size_category IN ('SMALL', 'MEDIUM', 'LARGE')),
    CONSTRAINT ck_parcels_weight CHECK (weight > 0 AND weight <= 50),
    CONSTRAINT ck_parcels_sender_receiver CHECK (sender_email <> receiver_email)
);

CREATE INDEX ix_parcels_status ON parcels (current_status) WHERE deleted = FALSE;
CREATE INDEX ix_parcels_sender ON parcels (sender_email);
CREATE INDEX ix_parcels_receiver ON parcels (receiver_email);
CREATE INDEX ix_parcels_target_apm ON parcels (target_apm_id);
CREATE INDEX ix_parcels_created_at ON parcels (created_at);
-- A lejárat-ellenőrző job ezt az indexet használja.
CREATE INDEX ix_parcels_ready_deadline ON parcels (pickup_deadline)
    WHERE current_status = 'READY_FOR_PICKUP' AND deleted = FALSE;

-- ---------------------------------------------------------------------
--  Nyomkövetési események (csak hozzáfűzés, nem módosíthatók)
-- ---------------------------------------------------------------------
CREATE TABLE trackings (
    id                BIGSERIAL    PRIMARY KEY,
    parcel_id         BIGINT       NOT NULL,
    apm_id            BIGINT,
    event_type        VARCHAR(50)  NOT NULL,
    event_description VARCHAR(500) NOT NULL,
    created_by        VARCHAR(100) NOT NULL,
    event_date        TIMESTAMP    NOT NULL DEFAULT now(),
    created_at        TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT fk_trackings_parcel FOREIGN KEY (parcel_id) REFERENCES parcels (id),
    CONSTRAINT fk_trackings_apm FOREIGN KEY (apm_id) REFERENCES apms (id)
);

CREATE INDEX ix_trackings_parcel ON trackings (parcel_id, event_date);

-- ---------------------------------------------------------------------
--  Értesítések (jelenleg csak IN_APP csatorna)
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
    id         BIGSERIAL    PRIMARY KEY,
    client_id  BIGINT       NOT NULL,
    parcel_id  BIGINT,
    channel    VARCHAR(20)  NOT NULL DEFAULT 'IN_APP',
    title      VARCHAR(150) NOT NULL,
    message    TEXT         NOT NULL,
    type       VARCHAR(50)  NOT NULL,
    is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
    sent_at    TIMESTAMP,
    created_at TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT fk_notifications_client FOREIGN KEY (client_id) REFERENCES clients (id),
    CONSTRAINT fk_notifications_parcel FOREIGN KEY (parcel_id) REFERENCES parcels (id)
);

CREATE INDEX ix_notifications_client ON notifications (client_id, created_at DESC);

-- ---------------------------------------------------------------------
--  Audit napló (csak hozzáfűzés)
-- ---------------------------------------------------------------------
CREATE TABLE audit_logs (
    id           BIGSERIAL    PRIMARY KEY,
    entity_type  VARCHAR(50)  NOT NULL,
    entity_id    BIGINT       NOT NULL,
    action       VARCHAR(50)  NOT NULL,
    performed_by VARCHAR(100) NOT NULL,
    details      TEXT         NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX ix_audit_logs_entity ON audit_logs (entity_type, entity_id, created_at DESC);
