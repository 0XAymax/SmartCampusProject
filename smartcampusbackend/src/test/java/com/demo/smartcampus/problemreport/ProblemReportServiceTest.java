package com.demo.smartcampus.problemreport;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.common.exception.ClassroomNotFoundException;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import(ProblemReportService.class)
class ProblemReportServiceTest {
    @Autowired private ProblemReportService service;
    @Autowired private UserRepository users;
    @Autowired private ClassroomRepository classrooms;

    @Test
    void reportsAreScopedToTheReporterAndAdminStatusUpdatesAreVisible() {
        User alice = users.save(new User("Alice", "alice@example.com", "hash", UserRole.STUDENT));
        User bob = users.save(new User("Bob", "bob@example.com", "hash", UserRole.TEACHER));
        Classroom room = classrooms.save(new Classroom("Lab", "IT", ClassroomType.LAB, 10, null));
        assertEquals(room.getId(), service.classrooms().getFirst().id());
        ProblemReportResponse report = service.create(alice.getEmail(),
                new ProblemReportRequest(room.getId(), ProblemCategory.NETWORK, "  Wi-Fi is down  "));
        assertEquals(ProblemStatus.OPEN, report.status());
        assertEquals("Wi-Fi is down", report.description());
        assertEquals(alice.getId(), report.reporterId());
        assertEquals(1, service.mine(alice.getEmail()).size());
        assertTrue(service.mine(bob.getEmail()).isEmpty());
        assertEquals(1, service.all().size());
        ProblemReportResponse updated = service.updateStatus(report.id(), new ProblemStatusRequest(ProblemStatus.IN_PROGRESS));
        assertEquals(ProblemStatus.IN_PROGRESS, updated.status());
        assertEquals(ProblemStatus.IN_PROGRESS, service.mine(alice.getEmail()).getFirst().status());
        assertEquals(ProblemStatus.RESOLVED,
                service.updateStatus(report.id(), new ProblemStatusRequest(ProblemStatus.RESOLVED)).status());
        assertEquals(ProblemStatus.OPEN,
                service.updateStatus(report.id(), new ProblemStatusRequest(ProblemStatus.OPEN)).status());
    }

    @Test
    void classroomProblemsIncludeEveryReporterButExcludeResolvedAndOtherRooms() {
        User alice = users.save(new User("Alice", "alice@example.com", "hash", UserRole.STUDENT));
        User bob = users.save(new User("Bob", "bob@example.com", "hash", UserRole.TEACHER));
        Classroom room = classrooms.save(new Classroom("Lab", "IT", ClassroomType.LAB, 10, null));
        Classroom other = classrooms.save(new Classroom("Other", "IT", ClassroomType.LAB, 10, null));
        UUID open = report(alice, room, "Open").id();
        UUID inProgress = report(bob, room, "In progress").id();
        service.updateStatus(inProgress, new ProblemStatusRequest(ProblemStatus.IN_PROGRESS));
        service.updateStatus(report(bob, room, "Fixed").id(), new ProblemStatusRequest(ProblemStatus.RESOLVED));
        report(alice, other, "Elsewhere");

        assertEquals(Set.of(open, inProgress), service.unresolvedForClassroom(room.getId()).stream()
                .map(ClassroomProblemResponse::id).collect(Collectors.toSet()));
        assertThrows(ClassroomNotFoundException.class, () -> service.unresolvedForClassroom(UUID.randomUUID()));
    }

    private ProblemReportResponse report(User reporter, Classroom room, String description) {
        return service.create(reporter.getEmail(),
                new ProblemReportRequest(room.getId(), ProblemCategory.OTHER, description));
    }

    @Test
    void missingRoomAndReportAreNotFound() {
        User member = users.save(new User("Member", "member@example.com", "hash", UserRole.STUDENT));
        assertThrows(ClassroomNotFoundException.class, () -> service.create(member.getEmail(),
                new ProblemReportRequest(UUID.randomUUID(), ProblemCategory.OTHER, "Broken")));
        assertThrows(ProblemReportNotFoundException.class,
                () -> service.updateStatus(UUID.randomUUID(), new ProblemStatusRequest(ProblemStatus.RESOLVED)));
    }
}
