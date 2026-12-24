package com.senior.infrastructure.logging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

class HttpErrorLoggingFilterTest {
    private final InvocationLogger logger = mock(InvocationLogger.class);
    private final HttpErrorLoggingFilter filter = new HttpErrorLoggingFilter(logger);

    @Test
    void logsMatchedErrorsButNotSuccessfulResponses() throws Exception {
        MockHttpServletRequest success = new MockHttpServletRequest("GET", "/api/v1/employees");
        filter.doFilter(success, new MockHttpServletResponse(), (request, response) -> {});
        verifyNoInteractions(logger);

        MockHttpServletRequest failure = new MockHttpServletRequest("DELETE", "/api/v1/employees/1");
        failure.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/employees/{id}");
        filter.doFilter(failure, new MockHttpServletResponse(),
                (request, response) -> ((HttpServletResponse) response).setStatus(404));
        verify(logger).httpError("DELETE", "/api/v1/employees/{id}", 404);
    }

    @Test
    void logsErrorsWithoutMatchedRouteEvenWhenChainThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/synthetic");
        FilterChain chain = (incoming, response) -> {
            ((HttpServletResponse) response).setStatus(500);
            throw new ServletException("synthetic failure");
        };
        assertThatThrownBy(() -> filter.doFilter(request, new MockHttpServletResponse(), chain))
                .isInstanceOf(ServletException.class);
        verify(logger).httpError("GET", null, 500);
    }
}
