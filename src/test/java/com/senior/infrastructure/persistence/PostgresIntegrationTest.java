package com.senior.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.senior.application.employee.interfaces.EmployeeEventPublisher;
import com.senior.infrastructure.events.outbox.OutboxProcessor;
import java.time.Instant;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"outbox.polling.enabled=false", "spring.kafka.listener.auto-startup=false"})
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class PostgresIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:17"));

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;
    @Autowired OutboxProcessor processor;
    @MockBean EmployeeEventPublisher publisher;

    @Test
    void appliesMigrationAndDoesNotReapplyIt() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(jdbc.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'public' "
                        + "and table_name in ('department', 'position', 'employees', 'outbox_events', 'employee_history')",
                Integer.class)).isEqualTo(5);
    }

    @Test
    void persistsEmployeeAndProcessesEventsWithPostgres() throws Exception {
        long departmentId = create("/api/v1/departments", "{\"name\":\"Synthetic\",\"costCenterCode\":\"100\"}");
        long positionId = create("/api/v1/positions", "{\"title\":\"Synthetic\",\"level\":\"Junior\"}");
        long employeeId = create("/api/v1/employees", "{\"name\":\"Synthetic\",\"email\":\"synthetic@example.test\","
                + "\"departmentId\":" + departmentId + ",\"positionId\":" + positionId + "}");

        mvc.perform(get("/api/v1/employees/search").param("department", "synthetic"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(employeeId));
        mvc.perform(delete("/api/v1/employees/{id}", employeeId)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/employees/{id}", employeeId)).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select status from employees where id = ?", String.class, employeeId))
                .isEqualTo("INACTIVE");
        var eventIds = jdbc.queryForList(
                "select event_id from outbox_events where employee_id = ? order by occurred_at",
                String.class, employeeId);
        assertThat(eventIds).hasSize(2);
        eventIds.forEach(id -> processor.process(id, Instant.now().plusSeconds(1)));
        verify(publisher, times(2)).publish(any());
        assertThat(jdbc.queryForObject("select count(*) from outbox_events where employee_id = ? and state = 'PROCESSED'",
                Integer.class, employeeId)).isEqualTo(2);
    }

    private long create(String path, String body) throws Exception {
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).path("id").asLong();
    }
}
