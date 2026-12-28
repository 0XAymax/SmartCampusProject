CREATE TABLE clubs (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    manager_id UUID REFERENCES users(id) ON DELETE SET NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT clubs_name_not_blank CHECK (LENGTH(TRIM(name)) > 0)
);
CREATE INDEX clubs_manager_idx ON clubs(manager_id);
ALTER TABLE reservations ADD COLUMN club_id UUID REFERENCES clubs(id) ON DELETE SET NULL;
CREATE INDEX reservations_club_idx ON reservations(club_id);

-- Existing flags are not evidence of an assignment to a particular club.
UPDATE users SET club_manager = FALSE WHERE club_manager = TRUE;
ALTER TABLE users ADD CONSTRAINT club_manager_student_only CHECK (NOT club_manager OR role = 'STUDENT');
