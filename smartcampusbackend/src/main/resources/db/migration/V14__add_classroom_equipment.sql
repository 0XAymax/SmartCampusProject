ALTER TABLE classrooms
    ADD COLUMN equipment JSONB NOT NULL DEFAULT '[]';
