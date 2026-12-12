-- ============================================================================
-- AegisHealth / Healthcare Management System - PostgreSQL Seed Data Script
-- ============================================================================
-- Purpose:
--   Populates the deployed PostgreSQL database with rich, realistic demo data:
--     - At least 2 users for every role:
--         * SuperAdmin (keeps existing DataInitializer SuperAdmin + adds 2nd)
--         * Admin (2 accounts + Admin profiles)
--         * Doctor (4 accounts + Doctor profiles across departments)
--         * Receptionist (2 accounts + Receptionist profiles)
--         * Patient (8 accounts + Patient profiles)
--     - 22 Appointments (past, today, and upcoming)
--     - 10 Health Reports with 23 Medication prescriptions
--     - 6 Doctor Leave entries (past/upcoming, full-day and half-day)
--
-- Default Password for ALL seeded accounts:
--   Healthcare@123
--   (BCrypt hash generated via Spring Security BCryptPasswordEncoder)
--
-- Safe & Idempotent:
--   - Uses a single transaction inside a DO $$ block.
--   - Skips inserting users/entities if their email already exists.
--   - Starts new IDs safely above existing rows and Hibernate's in-memory
--     pooled sequence block, then advances all Hibernate *_seq sequences
--     (increment by 50) so subsequent UI/API inserts never collide.
--
-- How to run:
--   1. Ensure the backend has started once (so Hibernate creates tables/sequences
--      in the `medico` schema).
--   2. Paste this entire script into the Supabase SQL Editor and click Run.
--      (Or run via: psql "$SPRING_DATASOURCE_URL" -f database/seed-data.sql)
-- ============================================================================

DO $$
DECLARE
    -- BCrypt hash of 'Healthcare@123'
    v_pwd CONSTANT VARCHAR(255) := '$2a$10$XWZvVFebT7iHGcael/99PeGrMAzgL3RASDLZj5Vp1nDt3AZNCAZ3u';
    v_now TIMESTAMP := NOW();

    -- Dynamic ID counters (placed safely above existing IDs & any cached 1..51 block)
    v_user_id BIGINT;
    v_admin_id BIGINT;
    v_doc_id BIGINT;
    v_rec_id BIGINT;
    v_pat_id BIGINT;
    v_appt_id BIGINT;
    v_leave_id BIGINT;
    v_hr_id BIGINT;
    v_med_id BIGINT;

    -- Actor references
    v_superadmin_id BIGINT;
    v_rec1_user_id BIGINT;
    v_rec2_user_id BIGINT;

    -- Doctor IDs & User IDs
    v_doc1_user_id BIGINT; v_doc1_id BIGINT;
    v_doc2_user_id BIGINT; v_doc2_id BIGINT;
    v_doc3_user_id BIGINT; v_doc3_id BIGINT;
    v_doc4_user_id BIGINT; v_doc4_id BIGINT;

    -- Patient IDs
    v_pat1_id BIGINT;
    v_pat2_id BIGINT;
    v_pat3_id BIGINT;
    v_pat4_id BIGINT;
    v_pat5_id BIGINT;
    v_pat6_id BIGINT;
    v_pat7_id BIGINT;
    v_pat8_id BIGINT;

    -- Appointment IDs used for Health Reports
    v_tmp_user_id BIGINT;
    v_tmp_appt_id BIGINT;
    v_tmp_hr_id BIGINT;
BEGIN
    -- Target the `medico` schema (transaction-local for pooled Supabase connections)
    PERFORM set_config('search_path', 'medico, public', true);

    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_user_id  FROM "User";
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_admin_id FROM admin;
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_doc_id   FROM doctor;
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_rec_id   FROM receptionist;
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_pat_id   FROM patient;
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_appt_id  FROM appointment;
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_leave_id FROM doctor_leave;
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_hr_id    FROM healthreport;
    SELECT GREATEST(COALESCE(MAX(id), 0) + 100, 1001) INTO v_med_id   FROM medication;

    -- ========================================================================
    -- 1. SUPER ADMINS (Use existing SuperAdmin + ensure at least 2)
    -- ========================================================================
    SELECT id INTO v_superadmin_id
    FROM "User"
    WHERE role = 'SuperAdmin'
    ORDER BY id
    LIMIT 1;

    IF v_superadmin_id IS NULL THEN
        v_superadmin_id := v_user_id;
        v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_superadmin_id, 'admin@healthcare.com', v_pwd, 'SuperAdmin', v_now, v_now);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM "User" WHERE email = 'superadmin2@healthcare.com') THEN
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_user_id, 'superadmin2@healthcare.com', v_pwd, 'SuperAdmin', v_now - INTERVAL '15 days', v_now);
        v_user_id := v_user_id + 1;
    END IF;

    -- ========================================================================
    -- 2. ADMINS (2 users + Admin profile rows)
    -- ========================================================================
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'admin1@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'admin1@healthcare.com', v_pwd, 'Admin', v_now - INTERVAL '30 days', v_now);

        INSERT INTO admin (id, name, contact, gender, dateOfBirth, age, address, user_id, created_time, updated_time)
        VALUES (v_admin_id, 'Aarav Mehta', '9820100001', 'Male', '1986-04-12', '40',
                '402 Skyline Residency, Bandra West, Mumbai', v_tmp_user_id, v_now - INTERVAL '30 days', v_now);
        v_admin_id := v_admin_id + 1;
    END IF;

    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'admin2@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'admin2@healthcare.com', v_pwd, 'Admin', v_now, v_now);

        INSERT INTO admin (id, name, contact, gender, dateOfBirth, age, address, user_id, created_time, updated_time)
        VALUES (v_admin_id, 'Priya Nair', '9820100002', 'Female', '1990-09-25', '36',
                '18 Palm Grove Avenue, Indiranagar, Bengaluru', v_tmp_user_id, v_now, v_now);
        v_admin_id := v_admin_id + 1;
    END IF;

    -- ========================================================================
    -- 3. DOCTORS (4 users + Doctor profile rows across specialities/departments)
    -- ========================================================================
    -- Doctor 1: Cardiology
    SELECT id INTO v_doc1_user_id FROM "User" WHERE email = 'dr.sharma@healthcare.com';
    IF v_doc1_user_id IS NULL THEN
        v_doc1_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_doc1_user_id, 'dr.sharma@healthcare.com', v_pwd, 'Doctor', v_now - INTERVAL '90 days', v_now);

        v_doc1_id := v_doc_id; v_doc_id := v_doc_id + 1;
        INSERT INTO doctor (id, name, contact, gender, dateOfBirth, age, address, joiningDate,
                            qualification, designation, specialities, department,
                            morningTiming, eveningTiming, visitingDays,
                            doctorImageName, imagedata, consultationCharge, user_id)
        VALUES (v_doc1_id, 'Dr. Rohan Sharma', '9820200001', 'Male', '1979-03-18', '47',
                '12 Marine Drive Towers, Mumbai', TO_CHAR(CURRENT_DATE - INTERVAL '3 years', 'YYYY-MM-DD'),
                'Bachelor of Surgery (MBBS)', 'Consultant', 'Cardiology', 'Medical/Surgical',
                '9:00 AM to 12:00 PM', '2:00 PM to 6:00 PM', 'Monday-Saturday',
                NULL, NULL, '800', v_doc1_user_id);
    ELSE
        SELECT id INTO v_doc1_id FROM doctor WHERE user_id = v_doc1_user_id;
    END IF;

    -- Doctor 2: Pediatrics
    SELECT id INTO v_doc2_user_id FROM "User" WHERE email = 'dr.patel@healthcare.com';
    IF v_doc2_user_id IS NULL THEN
        v_doc2_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_doc2_user_id, 'dr.patel@healthcare.com', v_pwd, 'Doctor', v_now - INTERVAL '60 days', v_now);

        v_doc2_id := v_doc_id; v_doc_id := v_doc_id + 1;
        INSERT INTO doctor (id, name, contact, gender, dateOfBirth, age, address, joiningDate,
                            qualification, designation, specialities, department,
                            morningTiming, eveningTiming, visitingDays,
                            doctorImageName, imagedata, consultationCharge, user_id)
        VALUES (v_doc2_id, 'Dr. Ananya Patel', '9820200002', 'Female', '1985-11-05', '41',
                '45 Navrangpura Enclave, Ahmedabad', TO_CHAR(CURRENT_DATE - INTERVAL '2 years', 'YYYY-MM-DD'),
                'Bachelor of Medicine', 'Specialist/Specialty Physician', 'Pediatrics', 'Emergency Department (ED)',
                '10:00 AM to 1:00 PM', '2:00 PM to 6:00 PM', 'Monday-Friday',
                NULL, NULL, '600', v_doc2_user_id);
    ELSE
        SELECT id INTO v_doc2_id FROM doctor WHERE user_id = v_doc2_user_id;
    END IF;

    -- Doctor 3: Orthopedic
    SELECT id INTO v_doc3_user_id FROM "User" WHERE email = 'dr.verma@healthcare.com';
    IF v_doc3_user_id IS NULL THEN
        v_doc3_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_doc3_user_id, 'dr.verma@healthcare.com', v_pwd, 'Doctor', v_now - INTERVAL '45 days', v_now);

        v_doc3_id := v_doc_id; v_doc_id := v_doc_id + 1;
        INSERT INTO doctor (id, name, contact, gender, dateOfBirth, age, address, joiningDate,
                            qualification, designation, specialities, department,
                            morningTiming, eveningTiming, visitingDays,
                            doctorImageName, imagedata, consultationCharge, user_id)
        VALUES (v_doc3_id, 'Dr. Vikram Verma', '9820200003', 'Male', '1981-07-22', '45',
                '78 Greater Kailash Part II, New Delhi', TO_CHAR(CURRENT_DATE - INTERVAL '18 months', 'YYYY-MM-DD'),
                'Bachelor of Surgery (MBBS)', 'Consultant', 'Orthopedic', 'Orthopedics',
                '9:00 AM to 12:00 PM', '2:00 PM to 6:00 PM', 'Monday-Saturday',
                NULL, NULL, '900', v_doc3_user_id);
    ELSE
        SELECT id INTO v_doc3_id FROM doctor WHERE user_id = v_doc3_user_id;
    END IF;

    -- Doctor 4: Radiology
    SELECT id INTO v_doc4_user_id FROM "User" WHERE email = 'dr.iyer@healthcare.com';
    IF v_doc4_user_id IS NULL THEN
        v_doc4_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_doc4_user_id, 'dr.iyer@healthcare.com', v_pwd, 'Doctor', v_now, v_now);

        v_doc4_id := v_doc_id; v_doc_id := v_doc_id + 1;
        INSERT INTO doctor (id, name, contact, gender, dateOfBirth, age, address, joiningDate,
                            qualification, designation, specialities, department,
                            morningTiming, eveningTiming, visitingDays,
                            doctorImageName, imagedata, consultationCharge, user_id)
        VALUES (v_doc4_id, 'Dr. Meera Iyer', '9820200004', 'Female', '1988-01-14', '38',
                '23 Besant Nagar, Chennai', TO_CHAR(CURRENT_DATE - INTERVAL '1 year', 'YYYY-MM-DD'),
                'Bachelor of Medicine', 'Specialist/Specialty Physician', 'Radiology', 'Medical/Surgical',
                '10:00 AM to 1:00 PM', 'N/A', 'Monday,Wednesday,Friday',
                NULL, NULL, '700', v_doc4_user_id);
    ELSE
        SELECT id INTO v_doc4_id FROM doctor WHERE user_id = v_doc4_user_id;
    END IF;

    -- ========================================================================
    -- 4. RECEPTIONISTS (2 users + Receptionist profile rows)
    -- ========================================================================
    SELECT id INTO v_rec1_user_id FROM "User" WHERE email = 'reception1@healthcare.com';
    IF v_rec1_user_id IS NULL THEN
        v_rec1_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_rec1_user_id, 'reception1@healthcare.com', v_pwd, 'Receptionist', v_now - INTERVAL '40 days', v_now);

        INSERT INTO receptionist (id, name, contact, gender, dateOfBirth, age, address,
                                  joiningDate, shiftTiming, dayOfWork, user_id)
        VALUES (v_rec_id, 'Neha Kulkarni', '9820300001', 'Female', '1994-06-19', '32',
                '14 Kothrud Colony, Pune', TO_CHAR(CURRENT_DATE - INTERVAL '14 months', 'YYYY-MM-DD'),
                '8am-12pm', 'Monday - Saturday', v_rec1_user_id);
        v_rec_id := v_rec_id + 1;
    END IF;

    SELECT id INTO v_rec2_user_id FROM "User" WHERE email = 'reception2@healthcare.com';
    IF v_rec2_user_id IS NULL THEN
        v_rec2_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_rec2_user_id, 'reception2@healthcare.com', v_pwd, 'Receptionist', v_now, v_now);

        INSERT INTO receptionist (id, name, contact, gender, dateOfBirth, age, address,
                                  joiningDate, shiftTiming, dayOfWork, user_id)
        VALUES (v_rec_id, 'Karan Malhotra', '9820300002', 'Male', '1992-12-03', '34',
                '90 Sector 17, Chandigarh', TO_CHAR(CURRENT_DATE - INTERVAL '8 months', 'YYYY-MM-DD'),
                '10am-3pm', 'Monday - Sunday', v_rec2_user_id);
        v_rec_id := v_rec_id + 1;
    END IF;

    -- ========================================================================
    -- 5. PATIENTS (8 users + Patient profile rows)
    -- ========================================================================
    -- Patient 1
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient1@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient1@healthcare.com', v_pwd, 'Patient', v_now - INTERVAL '210 days', v_now);
        v_pat1_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat1_id, 'Riya Deshmukh', '9820400001', 'Female', '1998-05-11', '28', '58', '165',
                '21 Shivaji Park, Dadar, Mumbai', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '210 days', v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat1_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- Patient 2
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient2@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient2@healthcare.com', v_pwd, 'Patient', v_now - INTERVAL '60 days', v_now);
        v_pat2_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat2_id, 'Siddharth Joshi', '9820400002', 'Male', '1990-02-20', '36', '76', '176',
                '54 Jubilee Hills, Hyderabad', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '60 days', v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat2_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- Patient 3
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient3@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient3@healthcare.com', v_pwd, 'Patient', v_now - INTERVAL '45 days', v_now);
        v_pat3_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat3_id, 'Kavita Rao', '9820400003', 'Female', '1982-08-09', '44', '64', '160',
                '11 Koramangala 4th Block, Bengaluru', v_rec2_user_id, v_rec2_user_id, v_now - INTERVAL '45 days', v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat3_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- Patient 4
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient4@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient4@healthcare.com', v_pwd, 'Patient', v_now - INTERVAL '30 days', v_now);
        v_pat4_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat4_id, 'Arjun Kapoor', '9820400004', 'Male', '1974-10-30', '52', '82', '174',
                '88 Alkapuri Society, Vadodara', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '30 days', v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat4_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- Patient 5
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient5@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient5@healthcare.com', v_pwd, 'Patient', v_now - INTERVAL '14 days', v_now);
        v_pat5_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat5_id, 'Sneha Gupta', '9820400005', 'Female', '2004-01-27', '22', '54', '162',
                '105 Gomti Nagar, Lucknow', v_rec2_user_id, v_rec2_user_id, v_now - INTERVAL '14 days', v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat5_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- Patient 6
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient6@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient6@healthcare.com', v_pwd, 'Patient', v_now - INTERVAL '7 days', v_now);
        v_pat6_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat6_id, 'Devansh Shah', '9820400006', 'Male', '1995-07-15', '31', '72', '178',
                '32 Satellite Road, Ahmedabad', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '7 days', v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat6_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- Patient 7
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient7@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient7@healthcare.com', v_pwd, 'Patient', v_now, v_now);
        v_pat7_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat7_id, 'Ishaan Chatterjee', '9820400007', 'Male', '2016-09-04', '10', '32', '138',
                '67 Salt Lake Sector V, Kolkata', v_rec2_user_id, v_rec2_user_id, v_now, v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat7_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- Patient 8
    SELECT id INTO v_tmp_user_id FROM "User" WHERE email = 'patient8@healthcare.com';
    IF v_tmp_user_id IS NULL THEN
        v_tmp_user_id := v_user_id; v_user_id := v_user_id + 1;
        INSERT INTO "User" (id, email, password, role, created_time, updated_time)
        VALUES (v_tmp_user_id, 'patient8@healthcare.com', v_pwd, 'Patient', v_now, v_now);
        v_pat8_id := v_pat_id; v_pat_id := v_pat_id + 1;
        INSERT INTO patient (id, name, contact, gender, dateOfBirth, age, weight, height, address,
                             created_by, updated_by, created_time, updated_time, user_id)
        VALUES (v_pat8_id, 'Nandini Krishnan', '9820400008', 'Female', '1968-11-21', '58', '66', '157',
                '9 Adyar Main Road, Chennai', v_rec1_user_id, v_rec1_user_id, v_now, v_now, v_tmp_user_id);
    ELSE
        SELECT id INTO v_pat8_id FROM patient WHERE user_id = v_tmp_user_id;
    END IF;

    -- ========================================================================
    -- 6. APPOINTMENTS, HEALTH REPORTS & MEDICATIONS
    --    * Past appointments -> completed with HealthReport + Medications
    --    * Today's appointments -> mix of arrived ('1') & pending ('0')
    --    * Future appointments -> upcoming schedule
    -- ========================================================================

    -- --- Appt 1 (200 days ago: Riya -> Dr. Sharma, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat1_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 200, 'YYYY-MM-DD') AND appointmentTime = '09:00 to 10:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat1_id, v_doc1_id, TO_CHAR(CURRENT_DATE - 200, 'YYYY-MM-DD'), '09:00 to 10:00',
                '800', '1', 'Card', '1', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '200 days', v_now - INTERVAL '200 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Mild Palpitations & Iron Deficiency',
                'ECG normal sinus rhythm. Advised iron-rich diet and hydration.',
                v_now - INTERVAL '200 days', v_doc1_user_id, v_doc1_user_id, v_now - INTERVAL '200 days', v_now - INTERVAL '200 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Ferrous Ascorbate', '100 mg', '0-1-0'),
            (v_med_id + 1, v_tmp_hr_id, 'Vitamin B-Complex', '500 mg', '1-0-0');
        v_med_id := v_med_id + 2;
    END IF;

    -- --- Appt 2 (45 days ago: Arjun -> Dr. Sharma, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat4_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 45, 'YYYY-MM-DD') AND appointmentTime = '10:00 to 11:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat4_id, v_doc1_id, TO_CHAR(CURRENT_DATE - 45, 'YYYY-MM-DD'), '10:00 to 11:00',
                '800', '1', 'UPI', '1', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '45 days', v_now - INTERVAL '45 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Essential Hypertension (Stage 1)',
                'BP 146/92 mmHg. Start low-dose antihypertensive and reduce sodium intake.',
                v_now - INTERVAL '45 days', v_doc1_user_id, v_doc1_user_id, v_now - INTERVAL '45 days', v_now - INTERVAL '45 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Telmisartan', '40 mg', '1-0-0'),
            (v_med_id + 1, v_tmp_hr_id, 'Atorvastatin', '10 mg', '0-0-1'),
            (v_med_id + 2, v_tmp_hr_id, 'Aspirin Low Dose', '75 mg', '0-1-0');
        v_med_id := v_med_id + 3;
    END IF;

    -- --- Appt 3 (30 days ago: Ishaan -> Dr. Patel, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat7_id AND doctorId = v_doc2_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 30, 'YYYY-MM-DD') AND appointmentTime = '10:00 to 11:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat7_id, v_doc2_id, TO_CHAR(CURRENT_DATE - 30, 'YYYY-MM-DD'), '10:00 to 11:00',
                '600', '1', 'Cash', '1', v_rec2_user_id, v_rec2_user_id, v_now - INTERVAL '30 days', v_now - INTERVAL '30 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Acute Pediatric Bronchitis',
                'Mild wheezing on auscultation. Warm fluids and nebulization as needed.',
                v_now - INTERVAL '30 days', v_doc2_user_id, v_doc2_user_id, v_now - INTERVAL '30 days', v_now - INTERVAL '30 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Amoxicillin Syrup', '250 mg/5ml', '1-0-1'),
            (v_med_id + 1, v_tmp_hr_id, 'Levosalbutamol Syrup', '1 mg/5ml', '1-1-1');
        v_med_id := v_med_id + 2;
    END IF;

    -- --- Appt 4 (21 days ago: Nandini -> Dr. Verma, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat8_id AND doctorId = v_doc3_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 21, 'YYYY-MM-DD') AND appointmentTime = '11:00 to 12:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat8_id, v_doc3_id, TO_CHAR(CURRENT_DATE - 21, 'YYYY-MM-DD'), '11:00 to 12:00',
                '900', '1', 'Card', '1', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '21 days', v_now - INTERVAL '21 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Bilateral Knee Osteoarthritis',
                'Mild joint space narrowing. Recommended physiotherapy and low-impact walking.',
                v_now - INTERVAL '21 days', v_doc3_user_id, v_doc3_user_id, v_now - INTERVAL '21 days', v_now - INTERVAL '21 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Calcium + Vitamin D3', '500 mg / 400 IU', '0-1-0'),
            (v_med_id + 1, v_tmp_hr_id, 'Diacerein', '50 mg', '1-0-1'),
            (v_med_id + 2, v_tmp_hr_id, 'Diclofenac Gel', 'Topical', '1-0-1');
        v_med_id := v_med_id + 3;
    END IF;

    -- --- Appt 5 (14 days ago: Siddharth -> Dr. Verma, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat2_id AND doctorId = v_doc3_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 14, 'YYYY-MM-DD') AND appointmentTime = '14:00 to 15:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat2_id, v_doc3_id, TO_CHAR(CURRENT_DATE - 14, 'YYYY-MM-DD'), '14:00 to 15:00',
                '900', '1', 'UPI', '1', v_rec2_user_id, v_rec2_user_id, v_now - INTERVAL '14 days', v_now - INTERVAL '14 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Lumbar Muscle Strain',
                'No radiculopathy. Rest for 5 days, hot fomentation twice daily.',
                v_now - INTERVAL '14 days', v_doc3_user_id, v_doc3_user_id, v_now - INTERVAL '14 days', v_now - INTERVAL '14 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Aceclofenac + Paracetamol', '100 mg / 325 mg', '1-0-1'),
            (v_med_id + 1, v_tmp_hr_id, 'Thiocolchicoside', '4 mg', '1-0-1'),
            (v_med_id + 2, v_tmp_hr_id, 'Pantoprazole', '40 mg', '1-0-0');
        v_med_id := v_med_id + 3;
    END IF;

    -- --- Appt 6 (10 days ago: Kavita -> Dr. Iyer, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat3_id AND doctorId = v_doc4_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 10, 'YYYY-MM-DD') AND appointmentTime = '10:00 to 11:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat3_id, v_doc4_id, TO_CHAR(CURRENT_DATE - 10, 'YYYY-MM-DD'), '10:00 to 11:00',
                '700', '1', 'Cash', '1', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '10 days', v_now - INTERVAL '10 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Chronic Maxillary Sinusitis',
                'CT PNS shows mild mucosal thickening. Saline nasal spray recommended.',
                v_now - INTERVAL '10 days', v_doc4_user_id, v_doc4_user_id, v_now - INTERVAL '10 days', v_now - INTERVAL '10 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Montelukast + Levocetirizine', '10 mg / 5 mg', '0-0-1'),
            (v_med_id + 1, v_tmp_hr_id, 'Fluticasone Nasal Spray', '50 mcg', '1-0-1');
        v_med_id := v_med_id + 2;
    END IF;

    -- --- Appt 7 (7 days ago: Sneha -> Dr. Patel, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat5_id AND doctorId = v_doc2_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 7, 'YYYY-MM-DD') AND appointmentTime = '11:00 to 12:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat5_id, v_doc2_id, TO_CHAR(CURRENT_DATE - 7, 'YYYY-MM-DD'), '11:00 to 12:00',
                '600', '1', 'UPI', '1', v_rec2_user_id, v_rec2_user_id, v_now - INTERVAL '7 days', v_now - INTERVAL '7 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Seasonal Viral Pyrexia',
                'Temp 100.8F at visit. Maintain oral hydration and monitor fever chart.',
                v_now - INTERVAL '7 days', v_doc2_user_id, v_doc2_user_id, v_now - INTERVAL '7 days', v_now - INTERVAL '7 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Paracetamol', '650 mg', '1-1-1'),
            (v_med_id + 1, v_tmp_hr_id, 'Vitamin C + Zinc', '500 mg', '0-1-0');
        v_med_id := v_med_id + 2;
    END IF;

    -- --- Appt 8 (4 days ago: Devansh -> Dr. Sharma, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat6_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 4, 'YYYY-MM-DD') AND appointmentTime = '15:00 to 16:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat6_id, v_doc1_id, TO_CHAR(CURRENT_DATE - 4, 'YYYY-MM-DD'), '15:00 to 16:00',
                '800', '1', 'Card', '1', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '4 days', v_now - INTERVAL '4 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Borderline Dyslipidemia',
                'LDL 148 mg/dL. Advised 30 min daily cardio and low saturated fat diet.',
                v_now - INTERVAL '4 days', v_doc1_user_id, v_doc1_user_id, v_now - INTERVAL '4 days', v_now - INTERVAL '4 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Rosuvastatin', '10 mg', '0-0-1'),
            (v_med_id + 1, v_tmp_hr_id, 'Omega-3 Fatty Acids', '1000 mg', '0-1-0');
        v_med_id := v_med_id + 2;
    END IF;

    -- --- Appt 9 (2 days ago: Arjun -> Dr. Sharma follow-up 50% charge, COMPLETED + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat4_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE - 2, 'YYYY-MM-DD') AND appointmentTime = '09:00 to 10:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat4_id, v_doc1_id, TO_CHAR(CURRENT_DATE - 2, 'YYYY-MM-DD'), '09:00 to 10:00',
                '400.0', '0', 'Cash', '1', v_rec1_user_id, v_rec1_user_id, v_now - INTERVAL '2 days', v_now - INTERVAL '2 days');

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Hypertension Follow-Up',
                'BP improved to 128/82 mmHg. Continue current antihypertensive regimen.',
                v_now - INTERVAL '2 days', v_doc1_user_id, v_doc1_user_id, v_now - INTERVAL '2 days', v_now - INTERVAL '2 days');

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Telmisartan', '40 mg', '1-0-0'),
            (v_med_id + 1, v_tmp_hr_id, 'Atorvastatin', '10 mg', '0-0-1');
        v_med_id := v_med_id + 2;
    END IF;

    -- --- Appt 10 (TODAY: Riya -> Dr. Sharma, COMPLETED TODAY + REPORT) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat1_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD') AND appointmentTime = '09:00 to 10:00') THEN
        v_tmp_appt_id := v_appt_id; v_appt_id := v_appt_id + 1;
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_appt_id, v_pat1_id, v_doc1_id, TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD'), '09:00 to 10:00',
                '800', '1', 'UPI', '1', v_rec1_user_id, v_rec1_user_id, v_now, v_now);

        v_tmp_hr_id := v_hr_id; v_hr_id := v_hr_id + 1;
        INSERT INTO healthreport (id, appointmentId, disease, notes, examinationDateTime, created_by, updated_by, created_time, updated_time)
        VALUES (v_tmp_hr_id, v_tmp_appt_id, 'Annual Cardiac Wellness Check',
                'Hemoglobin improved to 12.6 g/dL. Vitals stable, routine follow-up in 6 months.',
                v_now, v_doc1_user_id, v_doc1_user_id, v_now, v_now);

        INSERT INTO medication (id, healthReportId, medicineName, dosage, timing) VALUES
            (v_med_id,     v_tmp_hr_id, 'Cholecalciferol', '60000 IU', '1-0-0'),
            (v_med_id + 1, v_tmp_hr_id, 'Multivitamin Tablet', '1 Tab', '0-1-0');
        v_med_id := v_med_id + 2;
    END IF;

    -- --- Appts 11..16 (TODAY: Awaiting Doctor Consultation / Arrival Queue) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat2_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD') AND appointmentTime = '10:00 to 11:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat2_id, v_doc1_id, TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD'), '10:00 to 11:00',
                '800', '1', 'Cash', '1', v_rec1_user_id, v_rec1_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat3_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD') AND appointmentTime = '11:00 to 12:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat3_id, v_doc1_id, TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD'), '11:00 to 12:00',
                '800', '1', 'Card', '0', v_rec1_user_id, v_rec1_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat7_id AND doctorId = v_doc2_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD') AND appointmentTime = '10:00 to 11:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat7_id, v_doc2_id, TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD'), '10:00 to 11:00',
                '300.0', '0', 'UPI', '1', v_rec2_user_id, v_rec2_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat5_id AND doctorId = v_doc2_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD') AND appointmentTime = '14:00 to 15:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat5_id, v_doc2_id, TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD'), '14:00 to 15:00',
                '300.0', '0', 'Cash', '0', v_rec2_user_id, v_rec2_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat8_id AND doctorId = v_doc3_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD') AND appointmentTime = '11:00 to 12:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat8_id, v_doc3_id, TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD'), '11:00 to 12:00',
                '450.0', '0', 'Card', '1', v_rec1_user_id, v_rec1_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat6_id AND doctorId = v_doc4_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD') AND appointmentTime = '12:00 to 13:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat6_id, v_doc4_id, TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD'), '12:00 to 13:00',
                '700', '1', 'Cash', '0', v_rec2_user_id, v_rec2_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    -- --- Appts 17..22 (UPCOMING SCHEDULE: +1, +2, +3, +5, +7 days) ---
    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat4_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE + 1, 'YYYY-MM-DD') AND appointmentTime = '09:00 to 10:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat4_id, v_doc1_id, TO_CHAR(CURRENT_DATE + 1, 'YYYY-MM-DD'), '09:00 to 10:00',
                '400.0', '0', 'Cash', '0', v_rec1_user_id, v_rec1_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat1_id AND doctorId = v_doc3_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE + 2, 'YYYY-MM-DD') AND appointmentTime = '10:00 to 11:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat1_id, v_doc3_id, TO_CHAR(CURRENT_DATE + 2, 'YYYY-MM-DD'), '10:00 to 11:00',
                '900', '1', 'Cash', '0', v_rec2_user_id, v_rec2_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat2_id AND doctorId = v_doc4_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE + 3, 'YYYY-MM-DD') AND appointmentTime = '11:00 to 12:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat2_id, v_doc4_id, TO_CHAR(CURRENT_DATE + 3, 'YYYY-MM-DD'), '11:00 to 12:00',
                '700', '1', 'Cash', '0', v_rec1_user_id, v_rec1_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat3_id AND doctorId = v_doc2_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE + 4, 'YYYY-MM-DD') AND appointmentTime = '15:00 to 16:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat3_id, v_doc2_id, TO_CHAR(CURRENT_DATE + 4, 'YYYY-MM-DD'), '15:00 to 16:00',
                '600', '1', 'Cash', '0', v_rec2_user_id, v_rec2_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat6_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE + 5, 'YYYY-MM-DD') AND appointmentTime = '16:00 to 17:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat6_id, v_doc1_id, TO_CHAR(CURRENT_DATE + 5, 'YYYY-MM-DD'), '16:00 to 17:00',
                '400.0', '0', 'Cash', '0', v_rec1_user_id, v_rec1_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM appointment WHERE patientId = v_pat8_id AND doctorId = v_doc1_id
                   AND appointmentDate = TO_CHAR(CURRENT_DATE + 7, 'YYYY-MM-DD') AND appointmentTime = '09:00 to 10:00') THEN
        INSERT INTO appointment (id, patientId, doctorId, appointmentDate, appointmentTime,
                                 consultationCharge, consultationChargeType, paymentMode, arrive,
                                 created_by, updated_by, created_time, updated_time)
        VALUES (v_appt_id, v_pat8_id, v_doc1_id, TO_CHAR(CURRENT_DATE + 7, 'YYYY-MM-DD'), '09:00 to 10:00',
                '800', '1', 'Cash', '0', v_rec1_user_id, v_rec1_user_id, v_now, v_now);
        v_appt_id := v_appt_id + 1;
    END IF;

    -- ========================================================================
    -- 7. DOCTOR LEAVES (Past & Upcoming, Full-day & Half-day)
    -- ========================================================================
    IF NOT EXISTS (SELECT 1 FROM doctor_leave WHERE doctorId = v_doc1_id AND fromDate = TO_CHAR(CURRENT_DATE - 25, 'YYYY-MM-DD')) THEN
        INSERT INTO doctor_leave (id, doctorId, fromDate, toDate, fromTime, toTime, reason, created_by, updated_by, created_time, updated_time)
        VALUES (v_leave_id, v_doc1_id, TO_CHAR(CURRENT_DATE - 25, 'YYYY-MM-DD'), TO_CHAR(CURRENT_DATE - 25, 'YYYY-MM-DD'),
                NULL, NULL, 'Annual Cardiology Symposium', v_doc1_user_id, v_doc1_user_id, v_now - INTERVAL '30 days', v_now - INTERVAL '30 days');
        v_leave_id := v_leave_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM doctor_leave WHERE doctorId = v_doc1_id AND fromDate = TO_CHAR(CURRENT_DATE + 10, 'YYYY-MM-DD')) THEN
        INSERT INTO doctor_leave (id, doctorId, fromDate, toDate, fromTime, toTime, reason, created_by, updated_by, created_time, updated_time)
        VALUES (v_leave_id, v_doc1_id, TO_CHAR(CURRENT_DATE + 10, 'YYYY-MM-DD'), TO_CHAR(CURRENT_DATE + 10, 'YYYY-MM-DD'),
                '13:00', '17:00', 'Hospital CME Workshop (Afternoon)', v_doc1_user_id, v_doc1_user_id, v_now, v_now);
        v_leave_id := v_leave_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM doctor_leave WHERE doctorId = v_doc2_id AND fromDate = TO_CHAR(CURRENT_DATE + 12, 'YYYY-MM-DD')) THEN
        INSERT INTO doctor_leave (id, doctorId, fromDate, toDate, fromTime, toTime, reason, created_by, updated_by, created_time, updated_time)
        VALUES (v_leave_id, v_doc2_id, TO_CHAR(CURRENT_DATE + 12, 'YYYY-MM-DD'), TO_CHAR(CURRENT_DATE + 13, 'YYYY-MM-DD'),
                NULL, NULL, 'Family Function Outstation', v_doc2_user_id, v_doc2_user_id, v_now, v_now);
        v_leave_id := v_leave_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM doctor_leave WHERE doctorId = v_doc3_id AND fromDate = TO_CHAR(CURRENT_DATE - 12, 'YYYY-MM-DD')) THEN
        INSERT INTO doctor_leave (id, doctorId, fromDate, toDate, fromTime, toTime, reason, created_by, updated_by, created_time, updated_time)
        VALUES (v_leave_id, v_doc3_id, TO_CHAR(CURRENT_DATE - 12, 'YYYY-MM-DD'), TO_CHAR(CURRENT_DATE - 12, 'YYYY-MM-DD'),
                '09:00', '13:00', 'Orthopedic Trauma Seminar', v_doc3_user_id, v_doc3_user_id, v_now - INTERVAL '15 days', v_now - INTERVAL '15 days');
        v_leave_id := v_leave_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM doctor_leave WHERE doctorId = v_doc3_id AND fromDate = TO_CHAR(CURRENT_DATE + 15, 'YYYY-MM-DD')) THEN
        INSERT INTO doctor_leave (id, doctorId, fromDate, toDate, fromTime, toTime, reason, created_by, updated_by, created_time, updated_time)
        VALUES (v_leave_id, v_doc3_id, TO_CHAR(CURRENT_DATE + 15, 'YYYY-MM-DD'), TO_CHAR(CURRENT_DATE + 15, 'YYYY-MM-DD'),
                NULL, NULL, 'Personal Time Off', v_doc3_user_id, v_doc3_user_id, v_now, v_now);
        v_leave_id := v_leave_id + 1;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM doctor_leave WHERE doctorId = v_doc4_id AND fromDate = TO_CHAR(CURRENT_DATE + 8, 'YYYY-MM-DD')) THEN
        INSERT INTO doctor_leave (id, doctorId, fromDate, toDate, fromTime, toTime, reason, created_by, updated_by, created_time, updated_time)
        VALUES (v_leave_id, v_doc4_id, TO_CHAR(CURRENT_DATE + 8, 'YYYY-MM-DD'), TO_CHAR(CURRENT_DATE + 8, 'YYYY-MM-DD'),
                '10:00', '13:00', 'Radiology Equipment Calibration Review', v_doc4_user_id, v_doc4_user_id, v_now, v_now);
        v_leave_id := v_leave_id + 1;
    END IF;

    -- ========================================================================
    -- 8. ENRICH SAMPLE CLINICAL VITALS & ALLERGIES (idempotent updates)
    -- ========================================================================
    UPDATE "User" SET enabled = TRUE WHERE enabled IS NULL;

    UPDATE patient SET bloodGroup = 'O+', allergies = 'Penicillin', chronicConditions = 'Mild Anemia'
    WHERE id = v_pat1_id AND bloodGroup IS NULL;

    UPDATE patient SET bloodGroup = 'B+', allergies = 'None reported', chronicConditions = 'Lumbar Strain'
    WHERE id = v_pat2_id AND bloodGroup IS NULL;

    UPDATE patient SET bloodGroup = 'A+', allergies = 'Sulfa drugs', chronicConditions = 'Sinusitis'
    WHERE id = v_pat3_id AND bloodGroup IS NULL;

    UPDATE patient SET bloodGroup = 'AB+', allergies = 'Aspirin sensitivity', chronicConditions = 'Essential Hypertension'
    WHERE id = v_pat4_id AND bloodGroup IS NULL;

    UPDATE appointment
    SET bloodPressure = '126/82 mmHg', temperature = '98.4 F', pulseRate = '74 bpm', spo2 = '99%',
        chiefComplaint = 'Routine follow-up and mild fatigue'
    WHERE appointmentDate = TO_CHAR(CURRENT_DATE, 'YYYY-MM-DD')
      AND arrive = '1'
      AND bloodPressure IS NULL;

    -- ========================================================================
    -- 9. ADVANCE HIBERNATE SEQUENCES (increment by 50 pooled optimizer safe)
    -- ========================================================================
    PERFORM setval('medico.user_seq',         COALESCE((SELECT MAX(id) FROM medico."User"), 1) + 50, true);
    PERFORM setval('medico.admin_seq',        COALESCE((SELECT MAX(id) FROM medico.admin), 1) + 50, true);
    PERFORM setval('medico.doctor_seq',       COALESCE((SELECT MAX(id) FROM medico.doctor), 1) + 50, true);
    PERFORM setval('medico.receptionist_seq', COALESCE((SELECT MAX(id) FROM medico.receptionist), 1) + 50, true);
    PERFORM setval('medico.patient_seq',      COALESCE((SELECT MAX(id) FROM medico.patient), 1) + 50, true);
    PERFORM setval('medico.appointment_seq',  COALESCE((SELECT MAX(id) FROM medico.appointment), 1) + 50, true);
    PERFORM setval('medico.doctor_leave_seq', COALESCE((SELECT MAX(id) FROM medico.doctor_leave), 1) + 50, true);
    PERFORM setval('medico.healthreport_seq', COALESCE((SELECT MAX(id) FROM medico.healthreport), 1) + 50, true);
    PERFORM setval('medico.medication_seq',   COALESCE((SELECT MAX(id) FROM medico.medication), 1) + 50, true);
END $$;

-- Verification summary (displayed in Supabase SQL Editor results)
SELECT role, COUNT(*) AS user_count
FROM medico."User"
GROUP BY role
ORDER BY role;
