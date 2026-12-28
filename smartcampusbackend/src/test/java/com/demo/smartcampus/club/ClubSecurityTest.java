package com.demo.smartcampus.club;

import com.demo.smartcampus.auth.security.JwtAuthenticationFilter;
import com.demo.smartcampus.auth.security.SecurityConfig;
import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClubController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class ClubSecurityTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private ClubService clubs;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserService users;

    @Test
    void onlyAdminsManageClubsAndOnlyStudentsListOwnClubs() throws Exception {
        String body = "{\"name\":\"Chess\",\"active\":true}";
        mvc.perform(get("/api/clubs").with(user("student").roles("STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/clubs/mine").with(user("teacher").roles("TEACHER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/clubs/mine").with(user("student").roles("STUDENT"))).andExpect(status().isOk());
        mvc.perform(get("/api/clubs").with(user("admin").roles("ADMINISTRATOR"))).andExpect(status().isOk());
        mvc.perform(post("/api/clubs").with(user("student").roles("STUDENT"))
                .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/clubs").with(user("super").roles("SUPERADMIN"))
                .contentType("application/json").content(body)).andExpect(status().isCreated());
        mvc.perform(put("/api/clubs/00000000-0000-0000-0000-000000000001").with(user("teacher").roles("TEACHER"))
                .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/clubs").with(user("admin").roles("ADMINISTRATOR"))
                .contentType("application/json").content("{\"name\":\"  \",\"active\":true}"))
                .andExpect(status().isBadRequest());
    }
}
