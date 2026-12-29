package com.demo.smartcampus.reservation.controller;

import com.demo.smartcampus.auth.security.JwtAuthenticationFilter;
import com.demo.smartcampus.auth.security.SecurityConfig;
import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.reservation.dto.ReservationAttendeeOption;
import com.demo.smartcampus.reservation.dto.ReservationClassroomOption;
import com.demo.smartcampus.reservation.service.ReservationService;
import com.demo.smartcampus.student.Programme;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.service.UserService;
import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class ReservationOptionsSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservationService reservationService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    @Test
    void studentsAndTeachersCanRetrieveMinimalOptions() throws Exception {
        UUID classroomId = UUID.randomUUID();
        UUID attendeeId = UUID.randomUUID();
        when(reservationService.findClassroomOptions("student@example.com")).thenReturn(List.of(
                new ReservationClassroomOption(classroomId, "Room A", "IT", ClassroomType.REGULAR, 20,
                                List.of(ClassroomEquipment.PROJECTOR))));
        when(reservationService.findAttendeeOptions("teacher@example.com")).thenReturn(List.of(
                new ReservationAttendeeOption(attendeeId, "Student Name", UserRole.STUDENT, Programme.GI, 2)));

        mvc.perform(get("/api/reservations/classrooms").with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(classroomId.toString()))
                .andExpect(jsonPath("$[0].capacity").value(20))
                .andExpect(jsonPath("$[0].equipment[0]").value("PROJECTOR"))
                .andExpect(jsonPath("$[0].createdByEmail").doesNotExist());
        mvc.perform(get("/api/reservations/attendees").with(user("teacher@example.com").roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(attendeeId.toString()))
                .andExpect(jsonPath("$[0].programme").value("GI"))
                .andExpect(jsonPath("$[0].studyYear").value(2))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void availabilityRequiresAuthorizedUsersAndOffsetTimestamps() throws Exception {
        String start = "2030-01-02T10:00:00+01:00";
        String end = "2030-01-02T11:00:00+01:00";
        UUID id = UUID.randomUUID();
        when(reservationService.findAvailableClassrooms("student@example.com", OffsetDateTime.parse(start),
                OffsetDateTime.parse(end))).thenReturn(List.of(
                        new ReservationClassroomOption(id, "Room A", "IT", ClassroomType.REGULAR, 20,
                                List.of(ClassroomEquipment.PROJECTOR))));

        mvc.perform(get("/api/reservations/classrooms/available").param("startTime", start).param("endTime", end)
                        .with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()));
        mvc.perform(get("/api/reservations/classrooms/available").param("startTime", start).param("endTime", end)
                        .with(user("admin").roles("ADMINISTRATOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations/classrooms/available").param("startTime", start)
                        .with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/reservations/classrooms/available").param("startTime", "2030-01-02T10:00")
                        .param("endTime", end).with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reservationManagementRequiresAdministratorRole() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/reservations").with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/reservations/{id}/admin-cancel", id).with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/reservations/{id}/move", id).contentType("application/json")
                        .content("{\"classroomId\":\"" + UUID.randomUUID() + "\",\"startTime\":\""
                                + OffsetDateTime.now().plusDays(1) + "\",\"endTime\":\""
                                + OffsetDateTime.now().plusDays(1).plusHours(1) + "\"}")
                        .with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations").with(user("admin").roles("ADMINISTRATOR")))
                .andExpect(status().isOk());
        verify(reservationService, never()).cancelByAdministrator(id, "student");
    }

    @Test
    void rejectsAdministratorsAndAccountsRequiringPasswordChange() throws Exception {
        mvc.perform(get("/api/reservations/classrooms"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations/classrooms").with(user("admin").roles("ADMINISTRATOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations/attendees").with(user("admin").roles("ADMINISTRATOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations/attendees").with(user("student").authorities(
                        new SimpleGrantedAuthority("ROLE_STUDENT"), new SimpleGrantedAuthority("MUST_CHANGE_PASSWORD"))))
                .andExpect(status().isForbidden());
        verify(reservationService, never()).findClassroomOptions("admin");
        verify(reservationService, never()).findAttendeeOptions("student");
        verify(reservationService, never()).findAttendeeOptions("admin");
    }
}
