package com.demo.smartcampus.classroom.outage;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.common.exception.ClassroomNotFoundException;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoomOutageService {
    private static final List<ReservationStatus> ACTIVE = List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED);
    private final RoomOutageRepository outages;
    private final ClassroomRepository classrooms;
    private final ReservationRepository reservations;
    private final UserRepository users;

    public RoomOutageService(RoomOutageRepository outages, ClassroomRepository classrooms,
                             ReservationRepository reservations, UserRepository users) {
        this.outages = outages;
        this.classrooms = classrooms;
        this.reservations = reservations;
        this.users = users;
    }

    public List<RoomOutageResponse> list(UUID classroomId) {
        if (!classrooms.existsById(classroomId)) throw new ClassroomNotFoundException(classroomId);
        return outages.findByClassroom_IdOrderByStartTimeDescIdDesc(classroomId).stream()
                .map(RoomOutageResponse::from).toList();
    }

    @Transactional
    public RoomOutageResponse create(UUID classroomId, RoomOutageRequest request, String email) {
        Instant start = request.startTime().toInstant();
        Instant end = request.endTime().toInstant();
        if (!end.isAfter(start) || !end.isAfter(Instant.now())) {
            throw new IllegalArgumentException("The end must be in the future and after the start");
        }
        User admin = users.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        // Reservation creation and moves use the same room lock before checking conflicts.
        Classroom room = classrooms.findByIdForUpdate(classroomId)
                .orElseThrow(() -> new ClassroomNotFoundException(classroomId));
        if (outages.existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(classroomId, end, start)) {
            throw new ReservationConflictException("This outage overlaps another outage for the classroom");
        }
        if (reservations.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
                classroomId, ACTIVE, end, start)) {
            throw new ReservationConflictException("This outage overlaps an active reservation; move or cancel it first");
        }
        return RoomOutageResponse.from(outages.save(new RoomOutage(room, start, end, request.reason().trim(), admin)));
    }

    @Transactional
    public void delete(UUID classroomId, UUID outageId) {
        classrooms.findByIdForUpdate(classroomId).orElseThrow(() -> new ClassroomNotFoundException(classroomId));
        RoomOutage outage = outages.findByIdAndClassroom_Id(outageId, classroomId).orElseThrow(RoomOutageNotFoundException::new);
        outages.delete(outage);
    }
}
