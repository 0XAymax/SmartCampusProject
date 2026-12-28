package com.demo.smartcampus.common.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestLoggingFilterTest {

    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestLoggingFilter.class);

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @BeforeEach
    void captureLogs() {
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void stopCapturingLogs() {
        logger.detachAppender(appender);
        appender.stop();
    }

    @Test
    void logsDeniedRequestWithoutCredentialsOrQueryString() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/users/admins");
        request.setQueryString("token=secret-query");
        request.addHeader("Authorization", "Bearer secret-token");
        request.setContent("{\"password\":\"secret-password\"}".getBytes(StandardCharsets.UTF_8));

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) ->
                ((MockHttpServletResponse) res).setStatus(403));

        assertEquals(1, appender.list.size());
        ILoggingEvent event = appender.list.get(0);
        assertEquals(Level.INFO, event.getLevel());
        String message = event.getFormattedMessage();
        assertTrue(message.matches("HTTP POST /api/users/admins status=403 duration=\\d+ms"));
        assertFalse(message.contains("secret"));
        assertEquals(Ordered.HIGHEST_PRECEDENCE, RequestLoggingFilter.class.getAnnotation(Order.class).value());
    }

    @Test
    void logsSuccessfulResponseStatus() throws Exception {
        filter.doFilter(new MockHttpServletRequest("POST", "/api/classrooms"), new MockHttpServletResponse(),
                (req, res) -> ((MockHttpServletResponse) res).setStatus(201));

        assertEquals(1, appender.list.size());
        assertTrue(appender.list.get(0).getFormattedMessage().contains("status=201"));
    }

    @Test
    void logsUnhandledExceptionsAsServerErrorsAndPropagatesThem() {
        assertThrows(ServletException.class, () -> filter.doFilter(
                new MockHttpServletRequest("GET", "/api/classrooms"), new MockHttpServletResponse(),
                (req, res) -> { throw new ServletException("failure"); }));

        assertEquals(1, appender.list.size());
        assertTrue(appender.list.get(0).getFormattedMessage().contains("status=500"));
    }
}
