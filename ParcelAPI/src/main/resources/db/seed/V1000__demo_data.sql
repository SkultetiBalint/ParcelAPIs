-- =====================================================================
--  Demo adatok - CSAK a dev profilban fut (spring.flyway.locations
--  tartalmazza a classpath:db/seed helyet). Élesben nem töltődik be.
--
--  Tesztfelhasználók (jelszavak a README "Tesztfelhasználók" részében):
--    admin    - ADMIN
--    operator - OPERATOR
--    anna     - CLIENT (Nagy Anna)
--    bela     - CLIENT (Kovács Béla)
--  A jelszavak itt csak BCrypt hash formában szerepelnek.
-- =====================================================================

-- ---------------------------------------------------------------------
--  Ügyfelek
-- ---------------------------------------------------------------------
INSERT INTO clients (client_name, address, zipcode, city, phone, email, status, created_at, updated_at) VALUES
    ('Nagy Anna',      'Rákóczi út 12.',      '1088', 'Budapest', '+36301234567', 'anna.nagy@example.hu',      'ACTIVE', now() - INTERVAL '30 days', now() - INTERVAL '30 days'),
    ('Kovács Béla',    'Andrássy út 45.',     '1062', 'Budapest', '+36302345678', 'bela.kovacs@example.hu',    'ACTIVE', now() - INTERVAL '28 days', now() - INTERVAL '28 days'),
    ('Szabó Csilla',   'Bartók Béla út 8.',   '1114', 'Budapest', '+36303456789', 'csilla.szabo@example.hu',   'ACTIVE', now() - INTERVAL '25 days', now() - INTERVAL '25 days'),
    ('Tóth Dávid',     'Petőfi tér 3.',       '4024', 'Debrecen', '+36304567890', 'david.toth@example.hu',     'ACTIVE', now() - INTERVAL '22 days', now() - INTERVAL '22 days'),
    ('Horváth Eszter', 'Kossuth Lajos u. 7.', '6720', 'Szeged',   '+36305678901', 'eszter.horvath@example.hu', 'ACTIVE', now() - INTERVAL '20 days', now() - INTERVAL '20 days'),
    ('Varga Ferenc',   'Király u. 14.',       '7621', 'Pécs',     '+36306789012', 'ferenc.varga@example.hu',   'ACTIVE', now() - INTERVAL '18 days', now() - INTERVAL '18 days'),
    ('Kis Gábor',      'Fő utca 22.',         '9022', 'Győr',     '+36307890123', 'gabor.kis@example.hu',      'ACTIVE', now() - INTERVAL '15 days', now() - INTERVAL '15 days'),
    ('Molnár Hanna',   'Dózsa György út 5.',  '8200', 'Veszprém', '+36308901234', 'hanna.molnar@example.hu',   'ACTIVE', now() - INTERVAL '12 days', now() - INTERVAL '12 days'),
    ('Balogh István',  'Tisza Lajos krt. 9.', '6720', 'Szeged',   '+36309012345', 'istvan.balogh@example.hu',  'ACTIVE', now() - INTERVAL '10 days', now() - INTERVAL '10 days'),
    ('Farkas Júlia',   'Szabadság tér 1.',    '1054', 'Budapest', '+36309876543', 'julia.farkas@example.hu',   'ACTIVE', now() - INTERVAL '8 days',  now() - INTERVAL '8 days');

-- ---------------------------------------------------------------------
--  Tesztfelhasználók (BCrypt, cost 10)
-- ---------------------------------------------------------------------
INSERT INTO app_users (username, password_hash, role, client_id) VALUES
    ('admin',    '$2a$10$IJNA6vw0tqhzNlmW9X6MLeDYhvqD8GrMmJmXxn6Krtd93xHJoCgY6', 'ADMIN',    NULL),
    ('operator', '$2a$10$rLvVy09zlRsnSf/HnJD67OjpVOQKU5qZXQdDqKMZ52KOzkpBwL8LS', 'OPERATOR', NULL),
    ('anna',     '$2a$10$KTiinfltV0taPq1JkCCtoOy8Vx03gU4nZ/4vWqgZLWJcFN.MClPT6', 'CLIENT',
        (SELECT id FROM clients WHERE email = 'anna.nagy@example.hu')),
    ('bela',     '$2a$10$jq.VAQYTTZlEz2tukWVymeQoPvpmFPYul7Q0Mr/qjIs9J9fRvpQ9y', 'CLIENT',
        (SELECT id FROM clients WHERE email = 'bela.kovacs@example.hu'));

-- ---------------------------------------------------------------------
--  Automaták (a current_load a végén a csomagokból számolódik)
-- ---------------------------------------------------------------------
INSERT INTO apms (apm_code, name, address, zipcode, city, capacity, active, created_at, updated_at) VALUES
    ('APM-BP01',  'Budapest Astoria',   'Rákóczi út 1.',     '1088', 'Budapest', 30, TRUE,  now() - INTERVAL '60 days',  now() - INTERVAL '60 days'),
    ('APM-BP02',  'Budapest Nyugati',   'Teréz krt. 55.',    '1062', 'Budapest', 25, TRUE,  now() - INTERVAL '55 days',  now() - INTERVAL '55 days'),
    ('APM-BP03',  'Budapest Móricz',    'Bartók Béla út 3.', '1114', 'Budapest', 20, TRUE,  now() - INTERVAL '50 days',  now() - INTERVAL '50 days'),
    ('APM-DEB01', 'Debrecen Belváros',  'Piac utca 25.',     '4024', 'Debrecen', 25, TRUE,  now() - INTERVAL '45 days',  now() - INTERVAL '45 days'),
    ('APM-SZE01', 'Szeged Mars tér',    'Mars tér 12.',      '6720', 'Szeged',   18, TRUE,  now() - INTERVAL '40 days',  now() - INTERVAL '40 days'),
    ('APM-PEC01', 'Pécs Király utca',   'Király u. 18.',     '7621', 'Pécs',     15, TRUE,  now() - INTERVAL '35 days',  now() - INTERVAL '35 days'),
    ('APM-GYO01', 'Győr Vásárcsarnok',  'Bécsi kapu tér 8.', '9022', 'Győr',     20, TRUE,  now() - INTERVAL '30 days',  now() - INTERVAL '30 days'),
    ('APM-VES01', 'Veszprém Plaza',     'Budapest út 20.',   '8200', 'Veszprém', 12, FALSE, now() - INTERVAL '120 days', now() - INTERVAL '5 days');

-- ---------------------------------------------------------------------
--  Aktív csomagok - minden státusz megjelenik legalább egyszer
--  Oszlopok: szám, feladó, címzett, automata, státusz, súly, méret,
--            pickup kód, létrehozva (órával ezelőtt)
-- ---------------------------------------------------------------------
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight,
                     size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at,
                     created_at, updated_at)
SELECT v.num, v.sender, v.receiver, a.id, v.status, v.weight, v.size, v.code,
       CASE WHEN v.status IN ('READY_FOR_PICKUP', 'PICKED_UP', 'EXPIRED', 'RETURNED')
            THEN now() - make_interval(hours => v.delivered_h) + INTERVAL '3 days' END,
       CASE WHEN v.status IN ('READY_FOR_PICKUP', 'PICKED_UP', 'EXPIRED', 'RETURNED')
            THEN now() - make_interval(hours => v.delivered_h) END,
       CASE WHEN v.status = 'PICKED_UP' THEN now() - make_interval(hours => v.delivered_h - 6) END,
       now() - make_interval(hours => v.created_h),
       now() - make_interval(hours => LEAST(v.created_h, v.delivered_h))
FROM (VALUES
    ('PCL-ABC001', 'anna.nagy@example.hu',      'bela.kovacs@example.hu',   'APM-BP01',  'REGISTERED',       1.50, 'SMALL',  NULL,       2,   2),
    ('PCL-ABC002', 'bela.kovacs@example.hu',    'csilla.szabo@example.hu',  'APM-BP02',  'REGISTERED',       2.30, 'MEDIUM', NULL,       4,   4),
    ('PCL-ABC003', 'csilla.szabo@example.hu',   'anna.nagy@example.hu',     'APM-BP03',  'IN_TRANSIT',       0.80, 'SMALL',  NULL,      20,  20),
    ('PCL-ABC004', 'david.toth@example.hu',     'anna.nagy@example.hu',     'APM-DEB01', 'AT_DEPOT',         3.10, 'LARGE',  NULL,      30,  30),
    ('PCL-DEMO01', 'eszter.horvath@example.hu', 'anna.nagy@example.hu',     'APM-BP01',  'READY_FOR_PICKUP', 1.40, 'SMALL',  'K7M2Q9XA', 26,   2),
    ('PCL-DEMO02', 'ferenc.varga@example.hu',   'bela.kovacs@example.hu',   'APM-BP02',  'READY_FOR_PICKUP', 2.10, 'MEDIUM', 'P4T8W2ZC', 28,   3),
    ('PCL-DEMO03', 'gabor.kis@example.hu',      'hanna.molnar@example.hu',  'APM-BP01',  'READY_FOR_PICKUP', 0.90, 'SMALL',  'R6N3V8YD', 30,   5),
    ('PCL-DEMO04', 'anna.nagy@example.hu',      'istvan.balogh@example.hu', 'APM-SZE01', 'READY_FOR_PICKUP', 3.30, 'MEDIUM', 'H2J5L9QE', 32,   6),
    ('PCL-DEMO05', 'julia.farkas@example.hu',   'csilla.szabo@example.hu',  'APM-DEB01', 'READY_FOR_PICKUP', 4.50, 'LARGE',  'B3F7K2MN', 34,   8),
    ('PCL-ABC010', 'bela.kovacs@example.hu',    'anna.nagy@example.hu',     'APM-BP02',  'PICKED_UP',        1.00, 'SMALL',  'C8D4F6GH', 96,  80),
    ('PCL-ABC011', 'hanna.molnar@example.hu',   'gabor.kis@example.hu',     'APM-GYO01', 'PICKED_UP',        2.50, 'MEDIUM', 'J9K3L5MP', 120, 100),
    ('PCL-ABC012', 'istvan.balogh@example.hu',  'bela.kovacs@example.hu',   'APM-SZE01', 'EXPIRED',          1.80, 'SMALL',  'N2P6Q8RS', 200, 180),
    ('PCL-ABC013', 'julia.farkas@example.hu',   'anna.nagy@example.hu',     'APM-BP03',  'RETURNED',         0.60, 'SMALL',  'T3V5W7XY', 240, 220)
) AS v(num, sender, receiver, apm, status, weight, size, code, created_h, delivered_h)
JOIN apms a ON a.apm_code = v.apm;

-- ---------------------------------------------------------------------
--  Történeti csomagok a dashboard 14 napos diagramjához (lezárt státuszok,
--  így az automaták kihasználtságát nem befolyásolják)
-- ---------------------------------------------------------------------
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight,
                     size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at,
                     created_at, updated_at)
SELECT 'PCL-HIST' || lpad(g::text, 3, '0'),
       c1.email,
       c2.email,
       a.id,
       CASE WHEN g % 5 = 0 THEN 'EXPIRED' ELSE 'PICKED_UP' END,
       round((0.5 + (g % 7) * 0.6)::numeric, 2),
       (ARRAY['SMALL', 'MEDIUM', 'LARGE'])[1 + g % 3],
       NULL,
       now() - make_interval(days => d.day_offset) + INTERVAL '3 days',
       now() - make_interval(days => d.day_offset) + INTERVAL '6 hours',
       CASE WHEN g % 5 = 0 THEN NULL ELSE now() - make_interval(days => d.day_offset) + INTERVAL '20 hours' END,
       now() - make_interval(days => d.day_offset),
       now() - make_interval(days => d.day_offset)
FROM generate_series(1, 26) AS g
CROSS JOIN LATERAL (SELECT 1 + ((g * 7) % 13) AS day_offset) d
JOIN clients c1 ON c1.id = (SELECT min(id) FROM clients) + (g % 10)
JOIN clients c2 ON c2.id = (SELECT min(id) FROM clients) + ((g + 3) % 10)
JOIN apms a ON a.id = (SELECT min(id) FROM apms) + (g % 7);

-- ---------------------------------------------------------------------
--  Nyomkövetési események a státuszokból levezetve
-- ---------------------------------------------------------------------
INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, created_at)
SELECT p.id, p.target_apm_id, 'PARCEL_CREATED', 'Csomag rögzítve', 'operator', p.created_at, p.created_at
FROM parcels p;

INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, created_at)
SELECT p.id, NULL, 'IN_TRANSIT', 'A csomag úton van', 'operator',
       p.created_at + INTERVAL '1 hour', p.created_at + INTERVAL '1 hour'
FROM parcels p
WHERE p.current_status IN ('IN_TRANSIT', 'AT_DEPOT');

INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, created_at)
SELECT p.id, NULL, 'AT_DEPOT', 'A csomag a telephelyre érkezett', 'operator',
       p.created_at + INTERVAL '5 hours', p.created_at + INTERVAL '5 hours'
FROM parcels p
WHERE p.current_status = 'AT_DEPOT';

INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, created_at)
SELECT p.id, p.target_apm_id, 'READY_FOR_PICKUP', 'A csomag az automatában átvehető', 'operator',
       p.delivered_to_apm_at, p.delivered_to_apm_at
FROM parcels p
WHERE p.delivered_to_apm_at IS NOT NULL;

INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, created_at)
SELECT p.id, p.target_apm_id, 'PICKED_UP', 'A címzett átvette a csomagot', 'system', p.picked_up_at, p.picked_up_at
FROM parcels p
WHERE p.current_status = 'PICKED_UP';

INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, created_at)
SELECT p.id, p.target_apm_id, 'EXPIRED', 'Az átvételi határidő lejárt', 'system', p.pickup_deadline, p.pickup_deadline
FROM parcels p
WHERE p.current_status IN ('EXPIRED', 'RETURNED');

INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, created_at)
SELECT p.id, NULL, 'RETURNED', 'A csomag visszakerült a feladóhoz', 'operator',
       p.pickup_deadline + INTERVAL '1 day', p.pickup_deadline + INTERVAL '1 day'
FROM parcels p
WHERE p.current_status = 'RETURNED';

-- ---------------------------------------------------------------------
--  Értesítések
-- ---------------------------------------------------------------------
INSERT INTO notifications (client_id, parcel_id, channel, title, message, type, is_read, sent_at, created_at, updated_at)
SELECT c.id, p.id, 'IN_APP', 'A csomagod átvehető',
       'A(z) ' || p.parcel_number || ' csomag megérkezett a(z) ' || a.name || ' automatába. Átvételi kód: '
           || p.pickup_code || '.',
       'PARCEL_READY_FOR_PICKUP', FALSE, p.delivered_to_apm_at, p.delivered_to_apm_at, p.delivered_to_apm_at
FROM parcels p
JOIN clients c ON c.email = p.receiver_email
JOIN apms a ON a.id = p.target_apm_id
WHERE p.current_status = 'READY_FOR_PICKUP';

INSERT INTO notifications (client_id, parcel_id, channel, title, message, type, is_read, sent_at, created_at, updated_at)
SELECT c.id, p.id, 'IN_APP', 'A csomagot átvették',
       'A(z) ' || p.parcel_number || ' csomagot a címzett átvette.',
       'PICKUP_CONFIRMED', TRUE, p.picked_up_at, p.picked_up_at, p.picked_up_at
FROM parcels p
JOIN clients c ON c.email = p.sender_email
WHERE p.current_status = 'PICKED_UP' AND p.parcel_number NOT LIKE 'PCL-HIST%';

INSERT INTO notifications (client_id, parcel_id, channel, title, message, type, is_read, sent_at, created_at, updated_at)
SELECT c.id, p.id, 'IN_APP', 'Lejárt az átvételi határidő',
       'A(z) ' || p.parcel_number || ' csomag átvételi határideje lejárt.',
       'PICKUP_EXPIRED', FALSE, p.pickup_deadline, p.pickup_deadline, p.pickup_deadline
FROM parcels p
JOIN clients c ON c.email = p.receiver_email
WHERE p.current_status IN ('EXPIRED', 'RETURNED') AND p.parcel_number NOT LIKE 'PCL-HIST%';

-- ---------------------------------------------------------------------
--  Audit napló
-- ---------------------------------------------------------------------
INSERT INTO audit_logs (entity_type, entity_id, action, performed_by, details, created_at)
SELECT 'PARCEL', p.id, 'CREATE', 'operator', 'Csomag rögzítve (demo adat)', p.created_at
FROM parcels p;

INSERT INTO audit_logs (entity_type, entity_id, action, performed_by, details, created_at)
SELECT 'PARCEL', p.id, 'DELIVER_TO_APM', 'operator', 'Kiszállítva automatába (demo adat)', p.delivered_to_apm_at
FROM parcels p
WHERE p.delivered_to_apm_at IS NOT NULL;

-- ---------------------------------------------------------------------
--  Az automaták aktuális terhelése = a bennük lévő átvehető csomagok száma
-- ---------------------------------------------------------------------
UPDATE apms a
SET current_load = (SELECT count(*)
                    FROM parcels p
                    WHERE p.target_apm_id = a.id
                      AND p.current_status = 'READY_FOR_PICKUP'
                      AND p.deleted = FALSE);
