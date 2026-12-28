ALTER TABLE users
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE classrooms
    ALTER COLUMN created_by DROP NOT NULL;

ALTER TABLE classrooms
    DROP CONSTRAINT fk_classrooms_created_by;

ALTER TABLE classrooms
    ADD CONSTRAINT fk_classrooms_created_by
        FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL;
