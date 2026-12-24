package com.senior.infrastructure.events.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.domain.employee.EmployeeEvent;
import com.senior.infrastructure.events.consumer.EmployeeEventListener;
import com.senior.infrastructure.events.outbox.OutboxEventRepository;
import com.senior.infrastructure.events.outbox.OutboxProcessor;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "outbox.polling.enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class KafkaPostgresIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:17"));
    @Container
    static final KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("apache/kafka-native:3.8.0"));

    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("app.kafka.employee-topic", () -> "employee-events-integration");
        registry.add("spring.kafka.consumer.group-id", () -> "employee-history-integration");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired OutboxEventRepository outbox;
    @Autowired OutboxProcessor processor;
    @Autowired KafkaEmployeeEventPublisher publisher;
    @SpyBean EmployeeEventListener history;

    @Test
    void publishesOutboxThroughKafkaAndDeduplicatesRedelivery() throws Exception {
        long departmentId = create("/api/v1/departments", "{\"name\":\"Synthetic\",\"costCenterCode\":\"100\"}");
        long positionId = create("/api/v1/positions", "{\"title\":\"Synthetic\",\"level\":\"Junior\"}");
        long employeeId = create("/api/v1/employees", "{\"name\":\"Synthetic\",\"email\":\"kafka@example.test\","
                + "\"departmentId\":" + departmentId + ",\"positionId\":" + positionId + "}");
        mvc.perform(delete("/api/v1/employees/{id}", employeeId)).andExpect(status().isNoContent());

        var ids = jdbc.queryForList(
                "select event_id from outbox_events where employee_id = ? order by occurred_at",
                String.class, employeeId);
        assertThat(ids).hasSize(2);
        jdbc.execute("alter table employee_history add constraint test_block_history check (false) not valid");
        ids.forEach(id -> processor.process(id, Instant.now().plusSeconds(1)));
        assertThat(jdbc.queryForObject("select count(*) from outbox_events where state = 'PROCESSED'",
                Integer.class)).isEqualTo(2);
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> verify(history, atLeast(1)).consume(any()));
        assertThat(jdbc.queryForObject("select count(*) from employee_history", Integer.class)).isZero();
        jdbc.execute("alter table employee_history drop constraint test_block_history");
        await().atMost(Duration.ofSeconds(45)).untilAsserted(() ->
                assertThat(jdbc.queryForObject("select count(*) from employee_history where employee_id = ?",
                        Integer.class, employeeId)).isEqualTo(2));
        verify(history, atLeast(3)).consume(any());

        EmployeeEvent duplicate = outbox.findById(ids.get(0)).orElseThrow().event();
        EmployeeEvent marker = new EmployeeCreatedEvent(employeeId, Instant.now());
        publisher.publish(duplicate);
        publisher.publish(marker);
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(jdbc.queryForObject("select count(*) from employee_history where event_id = ?",
                        Integer.class, marker.eventId().toString())).isEqualTo(1));
        assertThat(jdbc.queryForObject("select count(*) from employee_history where employee_id = ?",
                Integer.class, employeeId)).isEqualTo(3);
    }

    private long create(String path, String body) throws Exception {
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).path("id").asLong();
    }
}
