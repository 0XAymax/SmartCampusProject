CREATE TABLE reservations (
    id UUID PRIMARY KEY,
    classroom_id UUID NOT NULL,
    organizer_id UUID NOT NULL,
    title VARCHAR(150) NOT NULL,
    reason VARCHAR(1000),
    start_time TIMESTAMP WITH TIME ZONE NOT NULL,
    end_time TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(25) NOT NULL,
    reviewed_by UUID,
    reviewed_at TIMESTAMP WITH TIME ZONE,
    review_comment VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_reservations_classroom
        FOREIGN KEY (classroom_id) REFERENCES classrooms (id),
    CONSTRAINT fk_reservations_organizer
        FOREIGN KEY (organizer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reservations_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_reservations_time_range CHECK (end_time > start_time),
    CONSTRAINT ck_reservations_status
        CHECK (status IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'CANCELLED'))
);

CREATE TABLE reservation_attendees (
    id UUID PRIMARY KEY,
    reservation_id UUID NOT NULL,
    user_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    responded_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_reservation_attendees_reservation
        FOREIGN KEY (reservation_id) REFERENCES reservations (id) ON DELETE CASCADE,
    CONSTRAINT fk_reservation_attendees_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_reservation_attendees_reservation_user UNIQUE (reservation_id, user_id),
    CONSTRAINT ck_reservation_attendees_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED'))
);

CREATE INDEX idx_reservations_room_schedule
    ON reservations (classroom_id, start_time, end_time)
    WHERE status IN ('PENDING_APPROVAL', 'APPROVED');

CREATE INDEX idx_reservations_organizer_start
    ON reservations (organizer_id, start_time);

CREATE INDEX idx_reservation_attendees_user_status
    ON reservation_attendees (user_id, status, reservation_id);
