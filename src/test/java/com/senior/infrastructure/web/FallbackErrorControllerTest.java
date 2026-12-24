package com.senior.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.RequestDispatcher;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class FallbackErrorControllerTest {
    private final FallbackErrorController controller = new FallbackErrorController();

    @Test
    void preservesValidErrorStatusesWithoutExposingDetails() {
        for (int status : new int[] {400, 404, 599}) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, status);
            request.setAttribute(RequestDispatcher.ERROR_MESSAGE, "synthetic-secret");
            var response = controller.error(request);
            assertThat(response.getStatusCode().value()).isEqualTo(status);
            assertThat(response.getBody().status()).isEqualTo(status);
            assertThat(response.getBody().message()).doesNotContain("synthetic-secret");
        }
    }

    @Test
    void defaultsToInternalErrorForMissingOrInvalidStatus() {
        for (Object status : Arrays.asList(null, "404", 399, 600)) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            if (status != null) request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, status);
            var response = controller.error(request);
            assertThat(response.getStatusCode().value()).isEqualTo(500);
            assertThat(response.getBody().message()).isEqualTo("Erro interno do servidor.");
        }
    }
}
