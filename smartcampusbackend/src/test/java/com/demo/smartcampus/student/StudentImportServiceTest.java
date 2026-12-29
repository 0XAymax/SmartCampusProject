package com.demo.smartcampus.student;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.notification.service.NotificationService;
import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.student.StudentImportReport.Change;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import({StudentImportService.class, StudentService.class, NotificationService.class})
class StudentImportServiceTest {
    @Autowired private StudentImportService imports;
    @Autowired private StudentService students;
    @Autowired private UserRepository users;
    @Autowired private ClassroomRepository classrooms;
    @Autowired private ReservationRepository reservations;

    @Test
    void classifiesEveryRowWithoutChangingAnything() {
        User moves = student("X000000001", Programme.API, 2);
        student("X000000002", Programme.GI, 2);
        student("X000000003", Programme.MGSI, 3);
        student("X000000004", Programme.GI, 1);
        student("X000000005", Programme.GI, 1);
        User absent = student("X000000006", Programme.GE, 1);

        StudentImportReport report = imports.preview(List.of(
                row(2, "x000000001", "GI", "1", "enrolled"),
                row(3, "X000000002", "GI", "2", "enrolled"),
                row(4, "X000000003", "", "", "graduated"),
                row(5, "X000000004", "GI", "1", "expelled"),
                row(6, "X000000005", "IID", "3", "enrolled"),
                row(7, "X000000099", "IMSD", "1", "enrolled")));

        assertEquals(List.of(Change.MOVE_UP, Change.REPEAT, Change.GRADUATED, Change.EXPELLED, Change.OTHER_CHANGE, Change.NEW),
                report.lines().stream().map(StudentImportReport.Line::change).toList());
        assertEquals(List.of(absent.getMassarCode()), report.notInFile().stream().map(StudentImportReport.Missing::massarCode).toList());
        assertEquals(Programme.API, users.findById(moves.getId()).orElseThrow().getProgramme());
        assertEquals(6, users.count());
    }

    @Test
    void wrongRowsAreExplainedAndSkipped() {
        User student = student("X000000001", Programme.GI, 1);
        List<StudentImportRow> rows = List.of(
                row(2, "X000000001", "GII", "2", "enrolled"),
                row(3, "X000000001", "GI", "2", "enrolled"),
                row(4, "X000000002", "GI", "4", "enrolled"),
                row(5, "X000000003", "GI", "", "enrolled"),
                row(6, "X000000004", "GI", "1", "expelled"),
                row(7, "12", "GI", "1", "enrolled"));

        StudentImportReport.Result result = imports.apply(rows, 0);

        assertEquals(Map.of(Change.PROBLEM, 6), result.counts());
        assertEquals(List.of("Programme “GII” does not exist", "This student is already higher in the file", "GI has no year 4",
                "The year is missing", "No student has this Massar code", "The Massar code must be one letter and 9 digits"),
                result.skipped().stream().map(StudentImportReport.Line::problem).toList());
        assertEquals(1, student.getStudyYear());
        assertEquals(1, users.count());
    }

    @Test
    void newAccountsReceiveAWorkingTemporaryPassword() {
        StudentImportReport.Result result = imports.apply(List.of(row(2, "x000000007", "STI", "1", "enrolled")), 0);

        User created = users.findByEmail("student2@example.com").orElseThrow();
        assertEquals("X000000007", created.getMassarCode());
        assertTrue(created.isMustChangePassword());
        assertTrue(new BCryptPasswordEncoder().matches(result.newAccounts().getFirst().temporaryPassword(), created.getPasswordHash()));
    }

    @Test
    void accountsWithoutACodeAreRecognisedByEmail() {
        User old = users.save(new User("Old Account", "student2@example.com", "hash", UserRole.STUDENT));

        StudentImportReport.Result result = imports.apply(List.of(row(2, "X000000008", "GE", "2", "enrolled")), 0);

        assertEquals(Map.of(Change.OTHER_CHANGE, 1), result.counts());
        assertEquals("X000000008", old.getMassarCode());
        assertEquals(1, users.count());
    }

    @Test
    void expulsionNeedsTheRightConfirmationThenClosesTheAccountAndFreesReservations() {
        User leaving = student("X000000001", Programme.GI, 1);
        User other = student("X000000002", Programme.GI, 1);
        Reservation own = reservation(leaving, other);
        Reservation invited = reservation(other, leaving);
        List<StudentImportRow> rows = List.of(row(2, "X000000001", "GI", "1", "expelled"));

        assertThrows(ReservationConflictException.class, () -> imports.apply(rows, null));
        assertThrows(ReservationConflictException.class, () -> imports.apply(rows, 2));
        assertTrue(leaving.isEnabled());
        imports.apply(rows, 1);

        assertFalse(leaving.isEnabled());
        assertEquals(Enrolment.EXPELLED, leaving.getEnrolment());
        assertEquals(ReservationStatus.CANCELLED, own.getStatus());
        assertEquals(InvitationStatus.DECLINED, answer(own, other));
        assertEquals(ReservationStatus.PENDING_APPROVAL, invited.getStatus());
        assertEquals(InvitationStatus.DECLINED, answer(invited, leaving));
        assertEquals(InvitationStatus.ACCEPTED, answer(invited, other));
        assertEquals(Map.of(Change.UNCHANGED, 1), imports.preview(rows).counts());
    }

    @Test
    void reEnrolmentGivesAccessBackAndCodesStayUnique() {
        User student = student("X000000001", Programme.GI, 1);
        student("X000000002", Programme.GI, 1);
        students.updateStudies(student.getId(), new StudiesRequest("X000000001", Programme.GI, 1, Enrolment.EXPELLED));
        assertFalse(student.isEnabled());
        students.updateStudies(student.getId(), new StudiesRequest("X000000001", Programme.GI, 2, Enrolment.ENROLLED));
        assertTrue(student.isEnabled());
        assertEquals(2, student.getStudyYear());
        assertThrows(ReservationConflictException.class, () -> students.updateStudies(student.getId(),
                new StudiesRequest("X000000002", Programme.GI, 2, Enrolment.ENROLLED)));
        assertThrows(IllegalArgumentException.class, () -> students.updateStudies(student.getId(),
                new StudiesRequest("X000000001", Programme.IMSD, 3, Enrolment.ENROLLED)));
        User teacher = users.save(new User("Teacher", "teacher@example.com", "hash", UserRole.TEACHER));
        assertThrows(IllegalArgumentException.class, () -> students.updateStudies(teacher.getId(),
                new StudiesRequest("X000000003", Programme.GI, 1, Enrolment.ENROLLED)));
        assertNull(teacher.getProgramme());
    }

    private User student(String code, Programme programme, int year) {
        User user = new User("Student " + code, code.toLowerCase() + "@example.com", "hash", UserRole.STUDENT);
        user.setStudies(code, programme, year);
        return users.saveAndFlush(user);
    }

    private Reservation reservation(User organizer, User invited) {
        Classroom room = classrooms.save(new Classroom("Room", "IT", ClassroomType.REGULAR, 10, null));
        Instant start = Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Reservation reservation = new Reservation(room, organizer, "Revision", null, start, start.plus(1, ChronoUnit.HOURS));
        reservation.addAttendee(new ReservationAttendee(organizer, InvitationStatus.ACCEPTED));
        reservation.addAttendee(new ReservationAttendee(invited, InvitationStatus.PENDING));
        return reservations.saveAndFlush(reservation);
    }

    private static InvitationStatus answer(Reservation reservation, User user) {
        return reservation.getAttendees().stream().filter(a -> a.getUser().equals(user)).findFirst().orElseThrow().getStatus();
    }

    private static StudentImportRow row(int line, String code, String programme, String year, String status) {
        return new StudentImportRow(line, code, "Last" + line, "First", "student" + line + "@example.com", programme, year, status);
    }
}
