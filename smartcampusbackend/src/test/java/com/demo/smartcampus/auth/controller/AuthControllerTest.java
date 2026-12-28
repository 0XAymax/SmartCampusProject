package com.demo.smartcampus.auth.controller;

import com.demo.smartcampus.auth.dto.LoginRequest;
import com.demo.smartcampus.auth.dto.LoginResponse;
import com.demo.smartcampus.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private AuthController authController;

    @BeforeEach
    void setUp() {
        authController = new AuthController(authService);
    }

    @Test
    void shouldReturn200OkWithLoginToken() {
        LoginRequest request = new LoginRequest("student@smartcampus.ma", "Password123");
        LoginResponse expectedResponse = new LoginResponse("signed.jwt.token", 3600000L);
        when(authService.login(any(LoginRequest.class))).thenReturn(expectedResponse);

        ResponseEntity<LoginResponse> responseEntity = authController.login(request);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals("signed.jwt.token", responseEntity.getBody().getAccessToken());
        assertEquals("Bearer", responseEntity.getBody().getTokenType());
        verify(authService).login(request);
    }

    @Test
    void shouldReturn204NoContentAndLogoutBearerToken() {
        ResponseEntity<Void> responseEntity = authController.logout("Bearer signed.jwt.token");

        assertEquals(HttpStatus.NO_CONTENT, responseEntity.getStatusCode());
        verify(authService).logout("signed.jwt.token");
    }
}
