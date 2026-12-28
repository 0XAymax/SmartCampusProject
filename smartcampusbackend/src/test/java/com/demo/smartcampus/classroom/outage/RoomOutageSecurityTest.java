package com.demo.smartcampus.classroom.outage;

import com.demo.smartcampus.auth.security.JwtAuthenticationFilter;
import com.demo.smartcampus.auth.security.SecurityConfig;
import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.user.service.UserService;
import java.util.List;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(RoomOutageController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class RoomOutageSecurityTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private RoomOutageService outages;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserService userService;

    @Test
    void onlyAdministratorsCanManageOutagesAndValidationIsEnforced() throws Exception {
        UUID room = UUID.randomUUID();
        UUID outage = UUID.randomUUID();
        String path = "/api/classrooms/" + room + "/outages";
        mvc.perform(get(path)).andExpect(status().isForbidden());
        mvc.perform(get(path).with(user("student").roles("STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(post(path).with(user("teacher").roles("TEACHER")).contentType("application/json").content("{\"startTime\":\"2030-01-01T10:00:00Z\",\"endTime\":\"2030-01-01T11:00:00Z\",\"reason\":\"Repair\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get(path).with(user("admin").authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"),
                new SimpleGrantedAuthority("MUST_CHANGE_PASSWORD")))).andExpect(status().isForbidden());
        when(outages.list(room)).thenReturn(List.of());
        mvc.perform(get(path).with(user("admin").roles("ADMINISTRATOR"))).andExpect(status().isOk());
        mvc.perform(post(path).with(user("admin").roles("ADMINISTRATOR")).contentType("application/json")
                .content("{\"startTime\":\"2030-01-01T10:00:00Z\",\"endTime\":\"2030-01-01T11:00:00Z\",\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
        when(outages.create(eq(room), any(), eq("admin"))).thenReturn(new RoomOutageResponse(
                outage, room, Instant.parse("2030-01-01T10:00:00Z"), Instant.parse("2030-01-01T11:00:00Z"),
                "Repair", null, Instant.now()));
        mvc.perform(post(path).with(user("admin").roles("ADMINISTRATOR")).contentType("application/json")
                .content("{\"startTime\":\"2030-01-01T10:00:00Z\",\"endTime\":\"2030-01-01T11:00:00Z\",\"reason\":\"Repair\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(outage.toString()));
        mvc.perform(delete(path + "/" + outage).with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        doThrow(new RoomOutageNotFoundException()).when(outages).delete(room, outage);
        mvc.perform(delete(path + "/" + outage).with(user("super").roles("SUPERADMIN")))
                .andExpect(status().isNotFound());
        verify(outages).delete(room, outage);
    }
}
