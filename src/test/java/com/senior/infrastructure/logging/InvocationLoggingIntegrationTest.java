package com.senior.infrastructure.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.core.OutputStreamAppender;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"outbox.polling.enabled=false", "spring.kafka.listener.auto-startup=false"})
@AutoConfigureMockMvc
class InvocationLoggingIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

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
    void logsControllerAndUseCaseInputAndOutputAsMaskedJson() throws Exception {
        mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Synthetic Name\",\"costCenterCode\":\"TEST-001\"}"))
                .andExpect(status().isCreated());

        List<JsonNode> events = events();
        JsonNode controllerInput = find(events, "controller", "input");
        JsonNode controllerOutput = find(events, "controller", "output");
        JsonNode useCaseInput = find(events, "usecase", "input");
        JsonNode useCaseOutput = find(events, "usecase", "output");

        assertThat(controllerInput.at("/data/request/name").asText()).isEqualTo("[REDACTED]");
        assertThat(controllerInput.at("/data/request/costCenterCode").asText()).isEqualTo("TEST-001");
        assertThat(controllerOutput.at("/data/status").asInt()).isEqualTo(201);
        assertThat(controllerOutput.at("/data/body/name").asText()).isEqualTo("[REDACTED]");
        assertThat(useCaseInput.at("/data/name").asText()).isEqualTo("[REDACTED]");
        assertThat(useCaseOutput.at("/data/name").asText()).isEqualTo("[REDACTED]");
        assertThat(controllerOutput.path("invocationId").asText())
                .isEqualTo(controllerInput.path("invocationId").asText());
        assertThat(useCaseOutput.path("invocationId").asText())
                .isEqualTo(useCaseInput.path("invocationId").asText());
        assertThat(appender.list).allSatisfy(event ->
                assertThat(event.getFormattedMessage()).doesNotContain("Synthetic Name"));
    }

    @Test
    void logsMissingReferenceAsErrorAndMasksEmployeeInput() throws Exception {
        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Synthetic Person","email":"synthetic@example.com",
                                 "departmentId":987654321,"positionId":1}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Recurso não encontrado."));

        List<JsonNode> events = events();
        JsonNode input = find(events, "controller", "input");
        JsonNode error = find(events, "usecase", "error");
        JsonNode httpError = find(events, "http", "error");

        assertThat(input.at("/data/request/name").asText()).isEqualTo("[REDACTED]");
        assertThat(input.at("/data/request/email").asText()).isEqualTo("[REDACTED]");
        assertThat(error.at("/error/status").asInt()).isEqualTo(404);
        assertThat(error.at("/error/message").asText()).isEqualTo("Recurso não encontrado.");
        assertThat(httpError.at("/error/status").asInt()).isEqualTo(404);
        assertThat(httpError.at("/error/message").asText()).isEqualTo("Recurso não encontrado.");
        assertThat(appender.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                .doesNotContain("Synthetic Person", "synthetic@example.com"));
    }

    @Test
    void logsHttpValidationErrorWithoutRequestBody() throws Exception {
        mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"costCenterCode\":\"TEST-001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Requisição inválida."));

        JsonNode error = find(events(), "http", "error");
        assertThat(error.at("/error/status").asInt()).isEqualTo(400);
        assertThat(error.at("/error/message").asText()).isEqualTo("Requisição inválida.");
        assertThat(error.has("data")).isFalse();
    }

    @Test
    void masksEmployeeFieldsInCreatedAndListedObjects() throws Exception {
        String department = mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Synthetic Dept\",\"costCenterCode\":\"LOG-100\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String position = mvc.perform(post("/api/v1/positions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Analyst\",\"level\":\"Junior\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long departmentId = mapper.readTree(department).path("id").asLong();
        long positionId = mapper.readTree(position).path("id").asLong();
        appender.list.clear();

        String employee = mapper.writeValueAsString(java.util.Map.of(
                "name", "Synthetic Person", "email", "synthetic-logs@example.com",
                "departmentId", departmentId, "positionId", positionId));
        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON).content(employee))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/employees")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON).content(employee))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Conflito com os dados existentes."));

        List<JsonNode> events = events();
        JsonNode created = events.stream()
                .filter(event -> "controller".equals(event.path("layer").asText())
                        && "output".equals(event.path("event").asText())
                        && "createEmployee".equals(event.path("method").asText()))
                .findFirst().orElseThrow();
        JsonNode listed = events.stream()
                .filter(event -> "controller".equals(event.path("layer").asText())
                        && "output".equals(event.path("event").asText())
                        && "employees".equals(event.path("method").asText()))
                .findFirst().orElseThrow();
        assertThat(created.at("/data/body/id").asText()).isEqualTo("[REDACTED]");
        assertThat(created.at("/data/body/name").asText()).isEqualTo("[REDACTED]");
        assertThat(created.at("/data/body/email").asText()).isEqualTo("[REDACTED]");
        assertThat(listed.at("/data/0/name").asText()).isEqualTo("[REDACTED]");
        assertThat(listed.at("/data/0/email").asText()).isEqualTo("[REDACTED]");
        JsonNode failure = find(events, "usecase", "error");
        assertThat(failure.at("/error/message").asText()).isEqualTo("Conflito com os dados existentes.");
        assertThat(find(events, "http", "error").at("/error/status").asInt()).isEqualTo(409);
        assertThat(appender.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                .doesNotContain("Synthetic Person", "synthetic-logs@example.com"));
    }

    @Test
    void frameworkAppenderSuppressesMessagesAndStackTraces() {
        for (String name : List.of(
                "org.springframework.web.servlet.mvc.support.DefaultHandlerExceptionResolver",
                "org.hibernate.engine.jdbc.spi.SqlExceptionHelper")) {
            Logger framework = (Logger) LoggerFactory.getLogger(name);
            assertThat(framework.isAdditive()).isFalse();
            @SuppressWarnings("unchecked")
            OutputStreamAppender<ILoggingEvent> safe =
                    (OutputStreamAppender<ILoggingEvent>) framework.getAppender("SAFE_FRAMEWORK");
            assertThat(safe).isNotNull();
            LoggingEvent event = new LoggingEvent(getClass().getName(), framework, Level.ERROR,
                    "synthetic-secret", new IllegalArgumentException("synthetic-secret"), null);
            String rendered = new String(safe.getEncoder().encode(event), StandardCharsets.UTF_8);
            assertThat(rendered).contains("[REDACTED]").doesNotContain("synthetic-secret");
        }
    }

    @Test
    void returnsStandardBodyForMissingRoute() throws Exception {
        mvc.perform(get("/route-that-does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Recurso não encontrado."));
    }

    @Test
    void fallbackErrorControllerDoesNotExposeContainerDetails() throws Exception {
        mvc.perform(get("/error")
                        .requestAttr("jakarta.servlet.error.status_code", 500)
                        .requestAttr("jakarta.servlet.error.message", "synthetic-secret"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Erro interno do servidor."));
        assertThat(appender.list).allSatisfy(event ->
                assertThat(event.getFormattedMessage()).doesNotContain("synthetic-secret"));
    }

    private List<JsonNode> events() {
        return appender.list.stream().map(event -> {
            try {
                return mapper.readTree(event.getFormattedMessage());
            } catch (Exception failure) {
                throw new AssertionError("Invalid JSON log", failure);
            }
        }).toList();
    }

    private JsonNode find(List<JsonNode> events, String layer, String type) {
        return events.stream()
                .filter(event -> layer.equals(event.path("layer").asText())
                        && type.equals(event.path("event").asText()))
                .findFirst().orElseThrow();
    }
}
