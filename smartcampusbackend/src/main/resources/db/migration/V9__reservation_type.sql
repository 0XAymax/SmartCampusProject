ALTER TABLE reservations ADD COLUMN reservation_type VARCHAR(20) NOT NULL DEFAULT 'STUDY';
ALTER TABLE reservations ADD CONSTRAINT ck_reservations_type
    CHECK (reservation_type IN ('COURSE', 'EXAM', 'STUDY', 'CLUB_MEETING', 'EVENT'));
