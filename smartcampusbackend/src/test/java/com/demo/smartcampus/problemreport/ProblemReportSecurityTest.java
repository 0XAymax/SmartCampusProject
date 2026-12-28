package com.demo.smartcampus.problemreport;

import com.demo.smartcampus.auth.security.JwtAuthenticationFilter;
import com.demo.smartcampus.auth.security.SecurityConfig;
import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.user.service.UserService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProblemReportController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class ProblemReportSecurityTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private ProblemReportService reports;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserService userService;

    @Test
    void roleBoundariesAndValidationAreEnforced() throws Exception {
        String path = "/api/problem-reports";
        String body = "{\"classroomId\":\"" + UUID.randomUUID() + "\",\"category\":\"OTHER\",\"description\":\"Broken\"}";
        mvc.perform(get(path + "/mine")).andExpect(status().isForbidden());
        mvc.perform(get(path).with(user("student").roles("STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(patch(path + "/" + UUID.randomUUID() + "/status").with(user("teacher").roles("TEACHER"))
                .contentType("application/json").content("{\"status\":\"RESOLVED\"}")).andExpect(status().isForbidden());
        mvc.perform(post(path).with(user("admin").roles("ADMINISTRATOR")).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        mvc.perform(get(path + "/mine").with(user("student").authorities(new SimpleGrantedAuthority("ROLE_STUDENT"),
                new SimpleGrantedAuthority("MUST_CHANGE_PASSWORD")))).andExpect(status().isForbidden());
        mvc.perform(get(path + "/classrooms").with(user("teacher").roles("TEACHER"))).andExpect(status().isOk());
        mvc.perform(get(path + "/mine").with(user("student").roles("STUDENT"))).andExpect(status().isOk());
        verify(reports).mine("student");
        UUID room = UUID.randomUUID();
        String unresolved = path + "/classrooms/" + room + "/unresolved";
        when(reports.unresolvedForClassroom(room)).thenReturn(List.of(new ClassroomProblemResponse(
                UUID.randomUUID(), ProblemCategory.OTHER, "Broken", ProblemStatus.OPEN, Instant.now())));
        mvc.perform(get(unresolved)).andExpect(status().isForbidden());
        mvc.perform(get(unresolved).with(user("admin").roles("ADMINISTRATOR"))).andExpect(status().isForbidden());
        mvc.perform(get(unresolved).with(user("student").roles("STUDENT"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].description").value("Broken"))
                .andExpect(jsonPath("$[0].reporterName").doesNotExist());
        mvc.perform(get(path).with(user("admin").roles("ADMINISTRATOR"))).andExpect(status().isOk());
        mvc.perform(post(path).with(user("student").roles("STUDENT")).contentType("application/json")
                .content(body.replace("Broken", "  "))).andExpect(status().isBadRequest());
        mvc.perform(post(path).with(user("student").roles("STUDENT")).contentType("application/json")
                .content(body.replace("OTHER", "UNKNOWN"))).andExpect(status().isBadRequest());
        mvc.perform(post(path).with(user("student").roles("STUDENT")).contentType("application/json").content(body))
                .andExpect(status().isCreated());
        verify(reports).create(eq("student"), any());
        UUID missing = UUID.randomUUID();
        doThrow(new ProblemReportNotFoundException()).when(reports).updateStatus(eq(missing), any());
        mvc.perform(patch(path + "/" + missing + "/status").with(user("super").roles("SUPERADMIN"))
                .contentType("application/json").content("{\"status\":\"RESOLVED\"}")).andExpect(status().isNotFound());
    }
}
