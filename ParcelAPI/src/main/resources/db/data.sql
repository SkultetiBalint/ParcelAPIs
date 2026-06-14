-- =====================================================================
--  ParcelAPI seed adatok
--  A schema.sql létrehozza a táblákat, ez a fájl pedig feltölti őket
--  alapértelmezett, demo adatokkal. Az UNIQUE oszlopokon ütköző sorokat
--  ON CONFLICT DO NOTHING figyelmen kívül hagyja, így minden indításnál
--  biztonságosan futtatható.
-- =====================================================================


-- ---------------------------------------------------------------------
--  ÜGYFELEK
-- ---------------------------------------------------------------------
INSERT INTO clients (client_name, address, zipcode, city, phone, email, status, role, created_at, updated_at) VALUES
    ('Nagy Anna',       'Rákóczi út 12.',     '1088', 'Budapest',  '+36301234567', 'anna.nagy@example.hu',       'ACTIVE', 'CLIENT', NOW() - INTERVAL '30 days', NOW() - INTERVAL '30 days'),
    ('Kovács Béla',     'Andrássy út 45.',    '1062', 'Budapest',  '+36302345678', 'bela.kovacs@example.hu',     'ACTIVE', 'CLIENT', NOW() - INTERVAL '28 days', NOW() - INTERVAL '28 days'),
    ('Szabó Csilla',    'Bartók Béla út 8.',  '1114', 'Budapest',  '+36303456789', 'csilla.szabo@example.hu',    'ACTIVE', 'CLIENT', NOW() - INTERVAL '25 days', NOW() - INTERVAL '25 days'),
    ('Tóth Dávid',      'Petőfi tér 3.',      '4024', 'Debrecen',  '+36304567890', 'david.toth@example.hu',      'ACTIVE', 'CLIENT', NOW() - INTERVAL '22 days', NOW() - INTERVAL '22 days'),
    ('Horváth Eszter',  'Kossuth Lajos u. 7.','6720', 'Szeged',    '+36305678901', 'eszter.horvath@example.hu',  'ACTIVE', 'CLIENT', NOW() - INTERVAL '20 days', NOW() - INTERVAL '20 days'),
    ('Varga Ferenc',    'Király u. 14.',      '7621', 'Pécs',      '+36306789012', 'ferenc.varga@example.hu',    'ACTIVE', 'CLIENT', NOW() - INTERVAL '18 days', NOW() - INTERVAL '18 days'),
    ('Kis Gábor',       'Fő utca 22.',        '9022', 'Győr',      '+36307890123', 'gabor.kis@example.hu',       'ACTIVE', 'CLIENT', NOW() - INTERVAL '15 days', NOW() - INTERVAL '15 days'),
    ('Molnár Hanna',    'Dózsa György út 5.', '8200', 'Veszprém',  '+36308901234', 'hanna.molnar@example.hu',    'ACTIVE', 'CLIENT', NOW() - INTERVAL '12 days', NOW() - INTERVAL '12 days'),
    ('Balogh István',   'Tisza Lajos krt. 9.','6720', 'Szeged',    '+36309012345', 'istvan.balogh@example.hu',   'ACTIVE', 'CLIENT', NOW() - INTERVAL '10 days', NOW() - INTERVAL '10 days'),
    ('Farkas Júlia',    'Szabadság tér 1.',   '1054', 'Budapest',  '+36309876543', 'julia.farkas@example.hu',    'ACTIVE', 'CLIENT', NOW() - INTERVAL '8 days',  NOW() - INTERVAL '8 days')
ON CONFLICT (email) DO NOTHING;


-- ---------------------------------------------------------------------
--  AUTOMATÁK
-- ---------------------------------------------------------------------
INSERT INTO apms (apm_code, name, address, zipcode, city, capacity, current_load, active, created_at, updated_at) VALUES
    ('APM-BP01',  'Budapest Astoria',     'Rákóczi út 1.',          '1088', 'Budapest',  30, 4, TRUE,  NOW() - INTERVAL '60 days', NOW() - INTERVAL '60 days'),
    ('APM-BP02',  'Budapest Nyugati',     'Teréz krt. 55.',         '1062', 'Budapest',  25, 1, TRUE,  NOW() - INTERVAL '55 days', NOW() - INTERVAL '55 days'),
    ('APM-BP03',  'Budapest Móricz',      'Bartók Béla út 3.',      '1114', 'Budapest',  20, 1, TRUE,  NOW() - INTERVAL '50 days', NOW() - INTERVAL '50 days'),
    ('APM-DEB01', 'Debrecen Belváros',    'Piac utca 25.',          '4024', 'Debrecen',  25, 1, TRUE,  NOW() - INTERVAL '45 days', NOW() - INTERVAL '45 days'),
    ('APM-SZE01', 'Szeged Mars tér',      'Mars tér 12.',           '6720', 'Szeged',    18, 0, TRUE,  NOW() - INTERVAL '40 days', NOW() - INTERVAL '40 days'),
    ('APM-PEC01', 'Pécs Király utca',     'Király u. 18.',          '7621', 'Pécs',      15, 0, TRUE,  NOW() - INTERVAL '35 days', NOW() - INTERVAL '35 days'),
    ('APM-GYO01', 'Győr Vásárcsarnok',    'Bécsi kapu tér 8.',      '9022', 'Győr',      20, 0, TRUE,  NOW() - INTERVAL '30 days', NOW() - INTERVAL '30 days'),
    ('APM-VES01', 'Veszprém Plaza',       'Budapest út 20.',        '8200', 'Veszprém',  12, 0, FALSE, NOW() - INTERVAL '120 days', NOW() - INTERVAL '5 days')
ON CONFLICT (apm_code) DO NOTHING;


-- ---------------------------------------------------------------------
--  CSOMAGOK — különböző státuszok demonstrálására
-- ---------------------------------------------------------------------

-- 1-2: Frissen rögzített csomagok
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC001', 'anna.nagy@example.hu', 'bela.kovacs@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'REGISTERED', 1.50, 'SMALL', NULL, NULL, NULL, NULL, FALSE,
       NOW() - INTERVAL '2 hours', NOW() - INTERVAL '2 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC001');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC002', 'bela.kovacs@example.hu', 'csilla.szabo@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'REGISTERED', 2.30, 'MEDIUM', NULL, NULL, NULL, NULL, FALSE,
       NOW() - INTERVAL '4 hours', NOW() - INTERVAL '4 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC002');

-- 3: Úton lévő csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC003', 'csilla.szabo@example.hu', 'david.toth@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-DEB01'),
       'IN_TRANSIT', 0.80, 'SMALL', NULL, NULL, NULL, NULL, FALSE,
       NOW() - INTERVAL '1 day', NOW() - INTERVAL '8 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC003');

-- 4: Automatába leadva, még nem lett "READY_FOR_PICKUP"
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC004', 'david.toth@example.hu', 'eszter.horvath@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'DELIVERED_TO_APM', 3.10, 'LARGE', NULL, NULL,
       NOW() - INTERVAL '6 hours', NULL, FALSE,
       NOW() - INTERVAL '1 day', NOW() - INTERVAL '6 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC004');

-- 5-9: Átvehető (READY_FOR_PICKUP) — pickup kóddal, mind érvényes 14 napig
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC005', 'eszter.horvath@example.hu', 'ferenc.varga@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'READY_FOR_PICKUP', 1.20, 'SMALL', 'A1B2C3D4',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '6 hours', NULL, FALSE,
       NOW() - INTERVAL '8 hours', NOW() - INTERVAL '6 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC005');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC006', 'ferenc.varga@example.hu', 'gabor.kis@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'READY_FOR_PICKUP', 5.50, 'LARGE', 'E5F6G7H8',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '12 hours', NULL, FALSE,
       NOW() - INTERVAL '14 hours', NOW() - INTERVAL '12 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC006');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC007', 'gabor.kis@example.hu', 'hanna.molnar@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'READY_FOR_PICKUP', 0.60, 'SMALL', 'I9J0K1L2',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '8 hours', NULL, FALSE,
       NOW() - INTERVAL '10 hours', NOW() - INTERVAL '8 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC007');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC008', 'hanna.molnar@example.hu', 'anna.nagy@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP03'),
       'READY_FOR_PICKUP', 2.80, 'MEDIUM', 'M3N4O5P6',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '18 hours', NULL, FALSE,
       NOW() - INTERVAL '20 hours', NOW() - INTERVAL '18 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC008');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC009', 'anna.nagy@example.hu', 'csilla.szabo@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-DEB01'),
       'READY_FOR_PICKUP', 4.20, 'LARGE', 'Q7R8S9T0',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '1 day', NULL, FALSE,
       NOW() - INTERVAL '2 days', NOW() - INTERVAL '1 day'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC009');

-- 10-11: Átvett csomagok (PICKED_UP)
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC010', 'bela.kovacs@example.hu', 'david.toth@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'PICKED_UP', 1.00, 'SMALL', 'U1V2W3X4',
       NOW() - INTERVAL '2 days', NOW() - INTERVAL '5 days', NOW() - INTERVAL '3 days', FALSE,
       NOW() - INTERVAL '6 days', NOW() - INTERVAL '3 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC010');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC011', 'csilla.szabo@example.hu', 'eszter.horvath@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'PICKED_UP', 2.50, 'MEDIUM', 'Y5Z6A7B8',
       NOW() - INTERVAL '4 days', NOW() - INTERVAL '7 days', NOW() - INTERVAL '5 days', FALSE,
       NOW() - INTERVAL '8 days', NOW() - INTERVAL '5 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC011');

-- 12: Lejárt (EXPIRED)
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-ABC012', 'david.toth@example.hu', 'ferenc.varga@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'EXPIRED', 1.80, 'SMALL', 'C9D0E1F2',
       NOW() - INTERVAL '2 days', NOW() - INTERVAL '5 days', NULL, FALSE,
       NOW() - INTERVAL '6 days', NOW() - INTERVAL '2 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-ABC012');

-- ---------------------------------------------------------------------
--  Demo csomagok lejáratának meghosszabbítása minden indításkor.
--  Ha az 'A1B2C3D4' .. 'Q7R8S9T0' kódokkal rendelkező READY_FOR_PICKUP
--  csomagok lejárata az aktuális dátum előtti, vagy 7 napon belüli, akkor
--  meghosszabbítjuk 14 napra. Így a demo átvétel mindig kipróbálható.
-- ---------------------------------------------------------------------
UPDATE parcels
SET pickup_deadline = NOW() + INTERVAL '14 days',
    updated_at = NOW()
WHERE current_status = 'READY_FOR_PICKUP'
  AND parcel_number IN ('PCL-ABC005', 'PCL-ABC006', 'PCL-ABC007', 'PCL-ABC008', 'PCL-ABC009')
  AND (pickup_deadline IS NULL OR pickup_deadline < NOW() + INTERVAL '7 days');


-- ---------------------------------------------------------------------
--  ÚJ DEMO csomagok átvételhez — 5 friss READY_FOR_PICKUP csomag
--  garantáltan érvényes 14 napos lejárattal és új pickup kódokkal.
--  Akkor sem dupláz, ha az alkalmazás többször elindul (parcel_number
--  alapján kizár).
-- ---------------------------------------------------------------------
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-DEMO01', 'anna.nagy@example.hu', 'bela.kovacs@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'READY_FOR_PICKUP', 1.40, 'SMALL', 'DEMO1234',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '2 hours', NULL, FALSE,
       NOW() - INTERVAL '4 hours', NOW() - INTERVAL '2 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-DEMO01');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-DEMO02', 'bela.kovacs@example.hu', 'csilla.szabo@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'READY_FOR_PICKUP', 2.10, 'MEDIUM', 'DEMO5678',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '3 hours', NULL, FALSE,
       NOW() - INTERVAL '5 hours', NOW() - INTERVAL '3 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-DEMO02');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-DEMO03', 'eszter.horvath@example.hu', 'gabor.kis@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP03'),
       'READY_FOR_PICKUP', 0.90, 'SMALL', 'DEMO9ABC',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '5 hours', NULL, FALSE,
       NOW() - INTERVAL '7 hours', NOW() - INTERVAL '5 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-DEMO03');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-DEMO04', 'hanna.molnar@example.hu', 'istvan.balogh@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-DEB01'),
       'READY_FOR_PICKUP', 3.30, 'MEDIUM', 'DEMODEF2',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '6 hours', NULL, FALSE,
       NOW() - INTERVAL '8 hours', NOW() - INTERVAL '6 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-DEMO04');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-DEMO05', 'julia.farkas@example.hu', 'ferenc.varga@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-SZE01'),
       'READY_FOR_PICKUP', 4.50, 'LARGE', 'DEMOXYZ9',
       NOW() + INTERVAL '14 days', NOW() - INTERVAL '8 hours', NULL, FALSE,
       NOW() - INTERVAL '10 hours', NOW() - INTERVAL '8 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-DEMO05');


-- ---------------------------------------------------------------------
--  DASHBOARD oszlopdiagram demo csomagok
--  26 darab csomag eloszlása az utolsó 13 napra. A created_at értékek
--  szándékosan eltérő napokra esnek, hogy a "Csomagok az elmúlt 14 napban"
--  oszlopdiagram látványos, változó magasságú sorozatot mutasson.
--  Mindegyik már nem aktív státuszban (PICKED_UP / EXPIRED), így a
--  futár- és átvétel-demók nem zavarodnak össze, az automaták
--  current_load mezőjére sincs hatásuk.
-- ---------------------------------------------------------------------

-- 13 napja: 1 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT01', 'anna.nagy@example.hu', 'bela.kovacs@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'PICKED_UP', 1.20, 'SMALL', 'CHRT0001',
       NOW() - INTERVAL '7 days', NOW() - INTERVAL '12 days', NOW() - INTERVAL '11 days', FALSE,
       NOW() - INTERVAL '13 days', NOW() - INTERVAL '11 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT01');

-- 12 napja: 2 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT02', 'bela.kovacs@example.hu', 'csilla.szabo@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'PICKED_UP', 0.80, 'SMALL', 'CHRT0002',
       NOW() - INTERVAL '6 days', NOW() - INTERVAL '11 days', NOW() - INTERVAL '10 days', FALSE,
       NOW() - INTERVAL '12 days', NOW() - INTERVAL '10 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT02');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT03', 'csilla.szabo@example.hu', 'david.toth@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-DEB01'),
       'EXPIRED', 2.50, 'MEDIUM', 'CHRT0003',
       NOW() - INTERVAL '6 days', NOW() - INTERVAL '11 days', NULL, FALSE,
       NOW() - INTERVAL '12 days', NOW() - INTERVAL '6 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT03');

-- 11 napja: 1 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT04', 'david.toth@example.hu', 'eszter.horvath@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-SZE01'),
       'PICKED_UP', 1.10, 'SMALL', 'CHRT0004',
       NOW() - INTERVAL '5 days', NOW() - INTERVAL '10 days', NOW() - INTERVAL '9 days', FALSE,
       NOW() - INTERVAL '11 days', NOW() - INTERVAL '9 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT04');

-- 10 napja: 3 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT05', 'eszter.horvath@example.hu', 'ferenc.varga@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-PEC01'),
       'PICKED_UP', 3.20, 'LARGE', 'CHRT0005',
       NOW() - INTERVAL '4 days', NOW() - INTERVAL '9 days', NOW() - INTERVAL '8 days', FALSE,
       NOW() - INTERVAL '10 days', NOW() - INTERVAL '8 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT05');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT06', 'ferenc.varga@example.hu', 'gabor.kis@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-GYO01'),
       'PICKED_UP', 0.60, 'SMALL', 'CHRT0006',
       NOW() - INTERVAL '4 days', NOW() - INTERVAL '9 days', NOW() - INTERVAL '8 days', FALSE,
       NOW() - INTERVAL '10 days', NOW() - INTERVAL '8 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT06');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT07', 'gabor.kis@example.hu', 'hanna.molnar@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'EXPIRED', 4.10, 'LARGE', 'CHRT0007',
       NOW() - INTERVAL '4 days', NOW() - INTERVAL '9 days', NULL, FALSE,
       NOW() - INTERVAL '10 days', NOW() - INTERVAL '4 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT07');

-- 9 napja: 2 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT08', 'hanna.molnar@example.hu', 'istvan.balogh@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP03'),
       'PICKED_UP', 1.80, 'SMALL', 'CHRT0008',
       NOW() - INTERVAL '3 days', NOW() - INTERVAL '8 days', NOW() - INTERVAL '7 days', FALSE,
       NOW() - INTERVAL '9 days', NOW() - INTERVAL '7 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT08');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT09', 'istvan.balogh@example.hu', 'julia.farkas@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-SZE01'),
       'PICKED_UP', 2.20, 'MEDIUM', 'CHRT0009',
       NOW() - INTERVAL '3 days', NOW() - INTERVAL '8 days', NOW() - INTERVAL '7 days', FALSE,
       NOW() - INTERVAL '9 days', NOW() - INTERVAL '7 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT09');

-- 8 napja: 1 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT10', 'julia.farkas@example.hu', 'anna.nagy@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'PICKED_UP', 0.90, 'SMALL', 'CHRT0010',
       NOW() - INTERVAL '2 days', NOW() - INTERVAL '7 days', NOW() - INTERVAL '6 days', FALSE,
       NOW() - INTERVAL '8 days', NOW() - INTERVAL '6 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT10');

-- 7 napja: 4 csomag (csúcsnap)
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT11', 'anna.nagy@example.hu', 'csilla.szabo@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'PICKED_UP', 1.50, 'SMALL', 'CHRT0011',
       NOW() - INTERVAL '1 days', NOW() - INTERVAL '6 days', NOW() - INTERVAL '5 days', FALSE,
       NOW() - INTERVAL '7 days', NOW() - INTERVAL '5 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT11');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT12', 'bela.kovacs@example.hu', 'david.toth@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-DEB01'),
       'PICKED_UP', 2.80, 'MEDIUM', 'CHRT0012',
       NOW() - INTERVAL '1 days', NOW() - INTERVAL '6 days', NOW() - INTERVAL '5 days', FALSE,
       NOW() - INTERVAL '7 days', NOW() - INTERVAL '5 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT12');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT13', 'csilla.szabo@example.hu', 'eszter.horvath@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-SZE01'),
       'PICKED_UP', 0.70, 'SMALL', 'CHRT0013',
       NOW() - INTERVAL '1 days', NOW() - INTERVAL '6 days', NOW() - INTERVAL '5 days', FALSE,
       NOW() - INTERVAL '7 days', NOW() - INTERVAL '5 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT13');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT14', 'david.toth@example.hu', 'ferenc.varga@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-PEC01'),
       'EXPIRED', 3.40, 'LARGE', 'CHRT0014',
       NOW() - INTERVAL '1 days', NOW() - INTERVAL '6 days', NULL, FALSE,
       NOW() - INTERVAL '7 days', NOW() - INTERVAL '1 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT14');

-- 6 napja: 1 további csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT15', 'eszter.horvath@example.hu', 'gabor.kis@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-GYO01'),
       'PICKED_UP', 1.30, 'SMALL', 'CHRT0015',
       NOW() + INTERVAL '0 days', NOW() - INTERVAL '5 days', NOW() - INTERVAL '4 days', FALSE,
       NOW() - INTERVAL '6 days', NOW() - INTERVAL '4 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT15');

-- 5 napja: 3 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT16', 'ferenc.varga@example.hu', 'hanna.molnar@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'PICKED_UP', 2.10, 'MEDIUM', 'CHRT0016',
       NOW() + INTERVAL '1 days', NOW() - INTERVAL '4 days', NOW() - INTERVAL '3 days', FALSE,
       NOW() - INTERVAL '5 days', NOW() - INTERVAL '3 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT16');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT17', 'gabor.kis@example.hu', 'istvan.balogh@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'PICKED_UP', 4.20, 'LARGE', 'CHRT0017',
       NOW() + INTERVAL '1 days', NOW() - INTERVAL '4 days', NOW() - INTERVAL '3 days', FALSE,
       NOW() - INTERVAL '5 days', NOW() - INTERVAL '3 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT17');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT18', 'hanna.molnar@example.hu', 'julia.farkas@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP03'),
       'PICKED_UP', 0.50, 'SMALL', 'CHRT0018',
       NOW() + INTERVAL '1 days', NOW() - INTERVAL '4 days', NOW() - INTERVAL '3 days', FALSE,
       NOW() - INTERVAL '5 days', NOW() - INTERVAL '3 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT18');

-- 4 napja: 1 csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT19', 'istvan.balogh@example.hu', 'anna.nagy@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-DEB01'),
       'PICKED_UP', 1.70, 'SMALL', 'CHRT0019',
       NOW() + INTERVAL '2 days', NOW() - INTERVAL '3 days', NOW() - INTERVAL '2 days', FALSE,
       NOW() - INTERVAL '4 days', NOW() - INTERVAL '2 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT19');

-- 3 napja: 4 csomag (második csúcsnap)
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT20', 'julia.farkas@example.hu', 'bela.kovacs@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-SZE01'),
       'PICKED_UP', 2.60, 'MEDIUM', 'CHRT0020',
       NOW() + INTERVAL '3 days', NOW() - INTERVAL '2 days', NOW() - INTERVAL '1 days', FALSE,
       NOW() - INTERVAL '3 days', NOW() - INTERVAL '1 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT20');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT21', 'anna.nagy@example.hu', 'csilla.szabo@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-PEC01'),
       'PICKED_UP', 1.40, 'SMALL', 'CHRT0021',
       NOW() + INTERVAL '3 days', NOW() - INTERVAL '2 days', NOW() - INTERVAL '1 days', FALSE,
       NOW() - INTERVAL '3 days', NOW() - INTERVAL '1 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT21');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT22', 'bela.kovacs@example.hu', 'eszter.horvath@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-GYO01'),
       'PICKED_UP', 3.80, 'LARGE', 'CHRT0022',
       NOW() + INTERVAL '3 days', NOW() - INTERVAL '2 days', NOW() - INTERVAL '1 days', FALSE,
       NOW() - INTERVAL '3 days', NOW() - INTERVAL '1 days'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT22');

INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT23', 'csilla.szabo@example.hu', 'gabor.kis@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP01'),
       'EXPIRED', 0.40, 'SMALL', 'CHRT0023',
       NOW() + INTERVAL '0 days', NOW() - INTERVAL '2 days', NULL, FALSE,
       NOW() - INTERVAL '3 days', NOW() - INTERVAL '1 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT23');

-- 2 napja: 1 további csomag
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT24', 'eszter.horvath@example.hu', 'hanna.molnar@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP02'),
       'PICKED_UP', 1.10, 'SMALL', 'CHRT0024',
       NOW() + INTERVAL '4 days', NOW() - INTERVAL '1 days', NOW() - INTERVAL '8 hours', FALSE,
       NOW() - INTERVAL '2 days', NOW() - INTERVAL '8 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT24');

-- 1 napja: 1 további csomag (a meglévők mellé)
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT25', 'gabor.kis@example.hu', 'istvan.balogh@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-BP03'),
       'PICKED_UP', 2.30, 'MEDIUM', 'CHRT0025',
       NOW() + INTERVAL '5 days', NOW() - INTERVAL '20 hours', NOW() - INTERVAL '4 hours', FALSE,
       NOW() - INTERVAL '1 days', NOW() - INTERVAL '4 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT25');

-- 0 nap (ma): 1 csomag a meglévő ~10 mellé
INSERT INTO parcels (parcel_number, sender_email, receiver_email, target_apm_id, current_status, weight, size_category, pickup_code, pickup_deadline, delivered_to_apm_at, picked_up_at, deleted, created_at, updated_at)
SELECT 'PCL-CHRT26', 'istvan.balogh@example.hu', 'julia.farkas@example.hu',
       (SELECT id FROM apms WHERE apm_code = 'APM-DEB01'),
       'REGISTERED', 1.90, 'SMALL', NULL, NULL, NULL, NULL, FALSE,
       NOW() - INTERVAL '1 hours', NOW() - INTERVAL '1 hours'
WHERE NOT EXISTS (SELECT 1 FROM parcels WHERE parcel_number = 'PCL-CHRT26');


-- ---------------------------------------------------------------------
--  TRACKING események — minimum egy esemény minden csomaghoz
-- ---------------------------------------------------------------------
INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, deleted, created_at, updated_at)
SELECT p.id,
       p.target_apm_id,
       'PARCEL_CREATED',
       'Csomag rögzítve a rendszerben (' || COALESCE(a.apm_code, '—') || ')',
       'system',
       p.created_at, FALSE, p.created_at, p.created_at
FROM parcels p
LEFT JOIN apms a ON a.id = p.target_apm_id
WHERE NOT EXISTS (
    SELECT 1 FROM trackings t WHERE t.parcel_id = p.id AND t.event_type = 'PARCEL_CREATED'
);

-- READY_FOR_PICKUP / DELIVERED / PICKED_UP / EXPIRED státuszúakhoz delivery esemény
INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, deleted, created_at, updated_at)
SELECT p.id,
       p.target_apm_id,
       'READY_FOR_PICKUP',
       'A csomag megérkezett az automatába és átvehető (' || a.apm_code || ')',
       'operator',
       p.delivered_to_apm_at, FALSE, p.delivered_to_apm_at, p.delivered_to_apm_at
FROM parcels p
JOIN apms a ON a.id = p.target_apm_id
WHERE p.delivered_to_apm_at IS NOT NULL
  AND p.current_status IN ('READY_FOR_PICKUP', 'DELIVERED_TO_APM', 'PICKED_UP', 'EXPIRED')
  AND NOT EXISTS (
      SELECT 1 FROM trackings t WHERE t.parcel_id = p.id AND t.event_type = 'READY_FOR_PICKUP'
  );

-- PICKED_UP státuszúakhoz pickup esemény
INSERT INTO trackings (parcel_id, apm_id, event_type, event_description, created_by, event_date, deleted, created_at, updated_at)
SELECT p.id,
       p.target_apm_id,
       'PICKED_UP',
       'A címzett átvette a csomagot az automatából',
       'client',
       p.picked_up_at, FALSE, p.picked_up_at, p.picked_up_at
FROM parcels p
WHERE p.picked_up_at IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM trackings t WHERE t.parcel_id = p.id AND t.event_type = 'PICKED_UP'
  );


-- ---------------------------------------------------------------------
--  ÉRTESÍTÉSEK — a READY_FOR_PICKUP csomagokhoz a címzettnek
-- ---------------------------------------------------------------------
INSERT INTO notifications (client_id, parcel_id, channel, title, message, type, is_read, sent_at, created_at, updated_at)
SELECT c.id,
       p.id,
       'IN_APP',
       'A csomag átvehető',
       'A(z) ' || p.parcel_number || ' csomag megérkezett az automatába (' || a.name || '). Átvételi kód: ' || p.pickup_code,
       'PARCEL_READY_FOR_PICKUP',
       FALSE,
       p.delivered_to_apm_at,
       p.delivered_to_apm_at,
       p.delivered_to_apm_at
FROM parcels p
JOIN clients c ON c.email = p.receiver_email
JOIN apms a ON a.id = p.target_apm_id
WHERE p.current_status = 'READY_FOR_PICKUP'
  AND NOT EXISTS (
      SELECT 1 FROM notifications n
      WHERE n.parcel_id = p.id AND n.type = 'PARCEL_READY_FOR_PICKUP'
  );

-- PICKED_UP állapothoz a feladónak megerősítő üzenet
INSERT INTO notifications (client_id, parcel_id, channel, title, message, type, is_read, sent_at, created_at, updated_at)
SELECT c.id,
       p.id,
       'IN_APP',
       'A csomagot átvették',
       'A(z) ' || p.parcel_number || ' csomagot a címzett átvette.',
       'PICKUP_CONFIRMED',
       TRUE,
       p.picked_up_at,
       p.picked_up_at,
       p.picked_up_at
FROM parcels p
JOIN clients c ON c.email = p.sender_email
WHERE p.current_status = 'PICKED_UP'
  AND NOT EXISTS (
      SELECT 1 FROM notifications n
      WHERE n.parcel_id = p.id AND n.type = 'PICKUP_CONFIRMED'
  );

-- Néhány "üdvözlő" értesítés az ügyfeleknek (típus: PARCEL_CREATED visszajelzés)
INSERT INTO notifications (client_id, parcel_id, channel, title, message, type, is_read, sent_at, created_at, updated_at)
SELECT c.id,
       NULL,
       'IN_APP',
       'Üdvözlünk a ParcelAPI-ban!',
       'Sikeresen regisztráltad a fiókot. Mostantól csomagokat küldhetsz és fogadhatsz a hálózatunkban.',
       'WELCOME',
       FALSE,
       c.created_at,
       c.created_at,
       c.created_at
FROM clients c
WHERE c.role = 'CLIENT'
  AND NOT EXISTS (
      SELECT 1 FROM notifications n
      WHERE n.client_id = c.id AND n.type = 'WELCOME'
  );


-- ---------------------------------------------------------------------
--  AUDIT LOG — pár példabejegyzés a műveletekhez
-- ---------------------------------------------------------------------
INSERT INTO audit_logs (entity_type, entity_id, action, performed_by, details, created_at)
SELECT 'PARCEL', p.id, 'CREATE', 'system',
       'Csomag létrehozva (cél automata: ' || COALESCE(a.apm_code, '—') || ')',
       p.created_at
FROM parcels p
LEFT JOIN apms a ON a.id = p.target_apm_id
WHERE NOT EXISTS (
    SELECT 1 FROM audit_logs al
    WHERE al.entity_type = 'PARCEL' AND al.entity_id = p.id AND al.action = 'CREATE'
);

INSERT INTO audit_logs (entity_type, entity_id, action, performed_by, details, created_at)
SELECT 'APM', a.id, 'CREATE', 'admin',
       'Automata létrehozva: ' || a.apm_code,
       a.created_at
FROM apms a
WHERE NOT EXISTS (
    SELECT 1 FROM audit_logs al
    WHERE al.entity_type = 'APM' AND al.entity_id = a.id AND al.action = 'CREATE'
);
