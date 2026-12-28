package com.demo.smartcampus.statistics;

import com.demo.smartcampus.auth.security.JwtAuthenticationFilter;
import com.demo.smartcampus.auth.security.SecurityConfig;
import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.user.service.UserService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatisticsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class StatisticsSecurityTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private StatisticsService statistics;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserService userService;

    @Test
    void onlyAdministratorsSeeStatistics() throws Exception {
        mvc.perform(get("/api/statistics/rooms").with(user("teacher").roles("TEACHER"))).andExpect(status().isForbidden());
        when(statistics.roomsCsv(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 2, 1))).thenReturn("classroom\n");
        mvc.perform(get("/api/statistics/rooms.csv?from=2030-01-01&to=2030-02-01").with(user("admin").roles("ADMINISTRATOR")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"room-usage.csv\""));
    }
}
