package com.demo.smartcampus.student;

import com.demo.smartcampus.auth.security.JwtAuthenticationFilter;
import com.demo.smartcampus.auth.security.SecurityConfig;
import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.user.service.UserService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class StudentSecurityTest {
    private static final String ROWS = "{\"rows\":[{\"line\":2,\"massarCode\":\"X000000001\"}],\"confirmedExpelled\":0}";
    @Autowired private MockMvc mvc;
    @MockitoBean private StudentService students;
    @MockitoBean private StudentImportService imports;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserService userService;

    @Test
    void onlyAdministratorsManageStudies() throws Exception {
        for (String role : List.of("STUDENT", "TEACHER")) {
            mvc.perform(post("/api/students/import/preview").contentType("application/json").content(ROWS)
                    .with(user("member").roles(role))).andExpect(status().isForbidden());
            mvc.perform(post("/api/students/import").contentType("application/json").content(ROWS)
                    .with(user("member").roles(role))).andExpect(status().isForbidden());
            mvc.perform(put("/api/students/{id}/studies", UUID.randomUUID()).contentType("application/json")
                    .content("{\"massarCode\":\"X000000001\",\"programme\":\"GI\",\"studyYear\":1,\"enrolment\":\"ENROLLED\"}")
                    .with(user("member").roles(role))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(students, imports);
        when(imports.preview(any())).thenReturn(new StudentImportReport(
                Map.of(StudentImportReport.Change.NEW, 1), List.of(), List.of()));
        mvc.perform(post("/api/students/import/preview").contentType("application/json").content(ROWS)
                .with(user("admin").roles("ADMINISTRATOR"))).andExpect(status().isOk()).andExpect(jsonPath("$.counts.NEW").value(1));
    }

    @Test
    void emptyFilesAndInvalidCodesAreRefused() throws Exception {
        mvc.perform(post("/api/students/import/preview").contentType("application/json").content("{\"rows\":[]}")
                .with(user("admin").roles("ADMINISTRATOR"))).andExpect(status().isBadRequest());
        mvc.perform(put("/api/students/{id}/studies", UUID.randomUUID()).contentType("application/json")
                .content("{\"massarCode\":\"123\",\"programme\":\"GI\",\"studyYear\":1,\"enrolment\":\"ENROLLED\"}")
                .with(user("admin").roles("ADMINISTRATOR"))).andExpect(status().isBadRequest());
    }
}
