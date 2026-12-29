ALTER TABLE users ADD COLUMN massar_code VARCHAR(10);
ALTER TABLE users ADD COLUMN programme VARCHAR(10);
ALTER TABLE users ADD COLUMN study_year INTEGER;
ALTER TABLE users ADD COLUMN enrolment VARCHAR(20) DEFAULT 'ENROLLED' NOT NULL;

ALTER TABLE users ADD CONSTRAINT uk_users_massar_code UNIQUE (massar_code);
ALTER TABLE users ADD CONSTRAINT ck_users_enrolment CHECK (enrolment IN ('ENROLLED', 'GRADUATED', 'EXPELLED'));
ALTER TABLE users ADD CONSTRAINT ck_users_studies CHECK (
    (programme IS NULL AND study_year IS NULL)
    OR (programme IS NOT NULL AND study_year IS NOT NULL AND study_year BETWEEN 1 AND 4)
);
ALTER TABLE users ADD CONSTRAINT ck_users_studies_student_only CHECK (
    role = 'STUDENT' OR (massar_code IS NULL AND programme IS NULL AND enrolment = 'ENROLLED')
);
CREATE INDEX idx_users_studies ON users (programme, study_year);
