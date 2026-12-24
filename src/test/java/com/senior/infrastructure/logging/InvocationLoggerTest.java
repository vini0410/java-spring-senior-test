package com.senior.infrastructure.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class InvocationLoggerTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final InvocationLogger invocationLogger = new InvocationLogger(mapper);
    private final Logger logger = (Logger) LoggerFactory.getLogger("com.senior.observability.invocations");
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void captureLogs() {
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void stopCapturingLogs() {
        logger.detachAppender(appender);
        appender.stop();
    }

    @Test
    void masksNestedKnownFieldsAndUnknownParameterNames() throws Exception {
        invocationLogger.input("usecase", "Example", "run", "id",
                new String[]{"payload"}, new Object[]{Map.of("items", List.of(
                        Map.of("userEmail", "synthetic@example.com", "api_key", "synthetic-secret", "count", 2)))});
        JsonNode first = mapper.readTree(appender.list.get(0).getFormattedMessage());
        assertThat(first.at("/data/payload/items/0/userEmail").asText()).isEqualTo("[REDACTED]");
        assertThat(first.at("/data/payload/items/0/api_key").asText()).isEqualTo("[REDACTED]");
        assertThat(first.at("/data/payload/items/0/count").asInt()).isEqualTo(2);

        invocationLogger.input("usecase", "Example", "run", "id", null,
                new Object[]{"synthetic@example.com"});
        JsonNode second = mapper.readTree(appender.list.get(1).getFormattedMessage());
        assertThat(second.at("/data/arg0").asText()).isEqualTo("[REDACTED]");
        assertThat(appender.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                .doesNotContain("synthetic@example.com", "synthetic-secret"));
    }

    @Test
    void replacesExceptionMessagesWithSafeStandardMessages() throws Exception {
        invocationLogger.error("usecase", "Example", "run", "id",
                new IllegalStateException("synthetic@example.com"));
        invocationLogger.error("usecase", "Example", "run", "id",
                new ResponseStatusException(HttpStatus.BAD_REQUEST));

        assertThat(appender.list).hasSize(2);
        JsonNode unexpected = mapper.readTree(appender.list.get(0).getFormattedMessage());
        JsonNode badRequest = mapper.readTree(appender.list.get(1).getFormattedMessage());
        assertThat(unexpected.at("/error/status").asInt()).isEqualTo(500);
        assertThat(unexpected.at("/error/message").asText()).isEqualTo("Erro interno do servidor.");
        assertThat(badRequest.at("/error/status").asInt()).isEqualTo(400);
        assertThat(badRequest.at("/error/message").asText()).isEqualTo("Requisição inválida.");
        assertThat(appender.list).allSatisfy(event ->
                assertThat(event.getFormattedMessage()).doesNotContain("synthetic@example.com"));
    }

    @Test
    void serializationFailureDoesNotEscapeLogging() {
        ObjectMapper failingMapper = mock(ObjectMapper.class);
        when(failingMapper.createObjectNode()).thenThrow(new IllegalStateException("failure"));
        InvocationLogger failingLogger = new InvocationLogger(failingMapper);

        assertThatCode(() -> failingLogger.input("usecase", "Example", "run", "id",
                new String[]{"value"}, new Object[]{"value"})).doesNotThrowAnyException();
        assertThatCode(() -> failingLogger.output("usecase", "Example", "run", "id", "value"))
                .doesNotThrowAnyException();
        assertThatCode(() -> failingLogger.error("usecase", "Example", "run", "id",
                new IllegalStateException("failure"))).doesNotThrowAnyException();
    }
}
