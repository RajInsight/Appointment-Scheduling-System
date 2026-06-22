-- =====================================================================
-- V2: Seed reference data + demo accounts.
-- Demo passwords (BCrypt-hashed below):
--   admin    / Admin@123     (ADMIN)
--   dr.house / Doctor@123    (DOCTOR -> doctor 1)
--   dr.grey  / Doctor@123    (DOCTOR -> doctor 2)
--   jdoe     / Patient@123   (PATIENT -> patient 1)
--   jroe     / Patient@123   (PATIENT -> patient 2)
-- =====================================================================

INSERT INTO doctors (id, version, created_at, updated_at, created_by, updated_by, deleted,
                     name, specialization, experience, consultation_fee, active)
VALUES (1, 0, now(), now(), 'system', 'system', false, 'Dr. Gregory House', 'Diagnostics', 25, 500.00, true),
       (2, 0, now(), now(), 'system', 'system', false, 'Dr. Meredith Grey', 'Cardiology', 12, 400.00, true),
       (3, 0, now(), now(), 'system', 'system', false, 'Dr. John Watson', 'General Medicine', 8, 300.00, true);

INSERT INTO doctor_available_days (doctor_id, day_of_week)
VALUES (1, 'MONDAY'), (1, 'TUESDAY'), (1, 'WEDNESDAY'), (1, 'THURSDAY'), (1, 'FRIDAY'),
       (2, 'MONDAY'), (2, 'WEDNESDAY'), (2, 'FRIDAY'),
       (3, 'TUESDAY'), (3, 'THURSDAY'), (3, 'SATURDAY');

INSERT INTO patients (id, version, created_at, updated_at, created_by, updated_by, deleted,
                      name, age, gender, phone, email, medical_history)
VALUES (1, 0, now(), now(), 'system', 'system', false, 'John Doe', 35, 'MALE', '+1-555-0100', 'john.doe@example.com', 'No known allergies'),
       (2, 0, now(), now(), 'system', 'system', false, 'Jane Roe', 28, 'FEMALE', '+1-555-0101', 'jane.roe@example.com', 'Asthma');

INSERT INTO users (id, version, created_at, updated_at, created_by, updated_by, deleted,
                   username, password, role, doctor_id, patient_id, enabled)
VALUES (1, 0, now(), now(), 'system', 'system', false,
        'admin', '$2a$10$paZJSyEWk4mu7dPL5Bp7G.fTBWfHkLpNp2xBHMUeuWARdpVt6ZB.W', 'ADMIN', NULL, NULL, true),
       (2, 0, now(), now(), 'system', 'system', false,
        'dr.house', '$2a$10$h8TOziLd0VqnocC177RRJ.EzX.fqxi.t3sgBakYBbbMTOMVQmsxj.', 'DOCTOR', 1, NULL, true),
       (3, 0, now(), now(), 'system', 'system', false,
        'dr.grey', '$2a$10$h8TOziLd0VqnocC177RRJ.EzX.fqxi.t3sgBakYBbbMTOMVQmsxj.', 'DOCTOR', 2, NULL, true),
       (4, 0, now(), now(), 'system', 'system', false,
        'jdoe', '$2a$10$me4K6yVw0yxaTWG72NMQHeYM.f.5k284Cm/UUOfORl4PFjhEIbYr.', 'PATIENT', NULL, 1, true),
       (5, 0, now(), now(), 'system', 'system', false,
        'jroe', '$2a$10$me4K6yVw0yxaTWG72NMQHeYM.f.5k284Cm/UUOfORl4PFjhEIbYr.', 'PATIENT', NULL, 2, true);

-- Advance identity sequences past the explicitly inserted ids.
SELECT setval(pg_get_serial_sequence('doctors', 'id'), (SELECT MAX(id) FROM doctors));
SELECT setval(pg_get_serial_sequence('patients', 'id'), (SELECT MAX(id) FROM patients));
SELECT setval(pg_get_serial_sequence('users', 'id'), (SELECT MAX(id) FROM users));
