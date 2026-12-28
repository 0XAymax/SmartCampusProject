package com.demo.smartcampus.notification.controller;

import com.demo.smartcampus.auth.security.JwtAuthenticationFilter;
import com.demo.smartcampus.auth.security.SecurityConfig;
import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.notification.service.NotificationNotFoundException;
import com.demo.smartcampus.notification.service.NotificationService;
import com.demo.smartcampus.user.service.UserService;
import java.util.List;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class NotificationSecurityTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private NotificationService notifications;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserService userService;

    @Test
    void endpointsRequireAnUnrestrictedAccountAndUseAuthenticatedIdentity() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isForbidden());
        mvc.perform(get("/api/notifications").with(user("student").authorities(
                new SimpleGrantedAuthority("ROLE_STUDENT"), new SimpleGrantedAuthority("MUST_CHANGE_PASSWORD"))))
                .andExpect(status().isForbidden());
        when(notifications.inbox("student", 0)).thenReturn(new NotificationService.Inbox(List.of(), false, 0));
        mvc.perform(get("/api/notifications").with(user("student").roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.unreadCount").value(0));
        UUID id = UUID.randomUUID();
        doThrow(new NotificationNotFoundException()).when(notifications).markRead("student", id);
        mvc.perform(patch("/api/notifications/{id}/read", id).with(user("student").roles("STUDENT")))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/notifications/read-all").with(user("admin").roles("ADMINISTRATOR")))
                .andExpect(status().isNoContent());
        verify(notifications).markAllRead("admin");
    }
}
