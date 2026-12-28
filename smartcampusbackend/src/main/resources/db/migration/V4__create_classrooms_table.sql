CREATE TABLE classrooms (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    department VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity > 0),
    created_by UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_classrooms_created_by
        FOREIGN KEY (created_by) REFERENCES users (id)
);

CREATE INDEX idx_classrooms_created_by ON classrooms (created_by);
