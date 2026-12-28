CREATE TABLE problem_reports (
    id UUID PRIMARY KEY,
    classroom_id UUID NOT NULL REFERENCES classrooms(id) ON DELETE CASCADE,
    reporter_id UUID REFERENCES users(id) ON DELETE SET NULL,
    category VARCHAR(20) NOT NULL CHECK (category IN ('EQUIPMENT', 'CLEANLINESS', 'NETWORK', 'OTHER')),
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_problem_reports_reporter ON problem_reports (reporter_id, created_at DESC);
CREATE INDEX idx_problem_reports_created ON problem_reports (created_at DESC);
