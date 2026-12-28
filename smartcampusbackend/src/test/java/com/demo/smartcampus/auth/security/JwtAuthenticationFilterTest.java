package com.demo.smartcampus.auth.security;

import com.demo.smartcampus.auth.service.JwtService;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.service.UserService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private final JwtService jwtService = new JwtService(
            "01234567890123456789012345678901",
            3600000L
    );

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldGrantBaseRoleAndClubManagerAuthority() throws Exception {
        User user = new User("Teacher", "teacher@example.com", "hashed", UserRole.TEACHER);
        user.setId(UUID.randomUUID());
        user.setClubManager(true);
        String token = jwtService.generateToken(user);

        UserService userService = mock(UserService.class);
        when(userService.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        FilterChain filterChain = mock(FilterChain.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userService);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        request.addHeader("Authorization", "Bearer " + token);
        filter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_TEACHER")));
        assertTrue(authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("CLUB_MANAGER")));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldMarkTemporaryAccountsAsRequiringPasswordChange() throws Exception {
        User user = new User("Student", "student@example.com", "hashed", UserRole.STUDENT);
        user.setId(UUID.randomUUID());
        user.setMustChangePassword(true);
        String token = jwtService.generateToken(user);

        UserService userService = mock(UserService.class);
        when(userService.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        FilterChain filterChain = mock(FilterChain.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userService);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("MUST_CHANGE_PASSWORD")));
    }
}