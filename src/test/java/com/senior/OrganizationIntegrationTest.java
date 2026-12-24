package com.senior;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.senior.application.employee.interfaces.CreateEmployee;
import com.senior.application.employee.interfaces.InactivateEmployee;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.infrastructure.events.consumer.EmployeeHistoryRepository;
import com.senior.infrastructure.events.outbox.OutboxEventRepository;
import com.senior.infrastructure.persistence.jpa.entities.Department;
import com.senior.infrastructure.persistence.jpa.entities.Position;
import com.senior.infrastructure.persistence.jpa.repositories.DepartmentRepository;
import com.senior.infrastructure.persistence.jpa.repositories.EmployeeRepository;
import com.senior.infrastructure.persistence.jpa.repositories.PositionRepository;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {"outbox.polling.enabled=false", "spring.kafka.listener.auto-startup=false"})
@AutoConfigureMockMvc
class OrganizationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EmployeeRepository employees;
    @Autowired DepartmentRepository departments;
    @Autowired PositionRepository positions;
    @Autowired CreateEmployee createEmployee;
    @Autowired InactivateEmployee inactivateEmployee;
    @Autowired TransactionTemplate transactions;
    @SpyBean OutboxEventRepository outbox;
    @Autowired EmployeeHistoryRepository history;

    @BeforeEach
    void clean() {
        history.deleteAll();
        outbox.deleteAll();
        employees.deleteAll();
        departments.deleteAll();
        positions.deleteAll();
    }

    @Test
    void createsDepartmentAndPositionWithUnchangedResponseFields() throws Exception {
        mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"RH\",\"costCenterCode\":\"100\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("RH"))
                .andExpect(jsonPath("$.costCenterCode").value("100"))
                .andExpect(jsonPath("$.*", hasSize(3)));
        mvc.perform(post("/api/v1/positions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Analista\",\"level\":\"Sênior\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Analista"))
                .andExpect(jsonPath("$.level").value("Sênior"))
                .andExpect(jsonPath("$.*", hasSize(3)));
    }

    @Test
    void validatesDepartmentFieldsAndPersistsOnlyValidRequests() throws Exception {
        String maximum = "x".repeat(255);
        String tooLong = "x".repeat(256);
        String created = mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", maximum, "costCenterCode", maximum))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(maximum))
                .andExpect(jsonPath("$.costCenterCode").value(maximum))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        Department saved = departments.findById(id).orElseThrow();
        assertThat(saved.getName()).isEqualTo(maximum);
        assertThat(saved.getCostCenterCode()).isEqualTo(maximum);

        List<String> invalid = List.of(
                "{\"costCenterCode\":\"100\"}",
                "{\"name\":\"RH\"}",
                "{\"name\":null,\"costCenterCode\":\"100\"}",
                "{\"name\":\"RH\",\"costCenterCode\":null}",
                "{\"name\":\" \",\"costCenterCode\":\"100\"}",
                "{\"name\":\"RH\",\"costCenterCode\":\" \"}",
                json.writeValueAsString(Map.of("name", tooLong, "costCenterCode", "100")),
                json.writeValueAsString(Map.of("name", "RH", "costCenterCode", tooLong)));
        for (String body : invalid) {
            mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(departments.count()).isEqualTo(1);
    }

    @Test
    void allowsDuplicateDepartmentValuesWithoutNormalization() throws Exception {
        String body = "{\"name\":\" RH \",\"costCenterCode\":\" 100 \"}";
        long first = create("/api/v1/departments", body);
        long second = create("/api/v1/departments", body);

        assertThat(first).isNotEqualTo(second);
        assertThat(departments.findById(second).orElseThrow().getName()).isEqualTo(" RH ");
        assertThat(departments.findById(second).orElseThrow().getCostCenterCode()).isEqualTo(" 100 ");
    }

    @Test
    void preservesWhitespaceAcceptedByExistingValidation() throws Exception {
        String body = json.writeValueAsString(Map.of("name", "\u2003", "costCenterCode", "\u2003"));
        long id = create("/api/v1/departments", body);

        assertThat(departments.findById(id).orElseThrow().getName()).isEqualTo("\u2003");
    }

    @Test
    void validatesPositionFieldsAndPreservesValuesAndDuplicates() throws Exception {
        String maximum = "x".repeat(255);
        String tooLong = "x".repeat(256);
        String body = json.writeValueAsString(Map.of("title", maximum, "level", "\u2003"));
        long first = create("/api/v1/positions", body);
        long second = create("/api/v1/positions", body);
        assertThat(first).isNotEqualTo(second);
        assertThat(positions.findById(first).orElseThrow().getTitle()).isEqualTo(maximum);
        assertThat(positions.findById(first).orElseThrow().getLevel()).isEqualTo("\u2003");

        for (String invalid : List.of(
                "{\"level\":\"Pleno\"}", "{\"title\":\"Analista\"}",
                "{\"title\":\" \",\"level\":\"Pleno\"}", "{\"title\":\"Analista\",\"level\":\" \"}",
                json.writeValueAsString(Map.of("title", tooLong, "level", "Pleno")),
                json.writeValueAsString(Map.of("title", "Analista", "level", tooLong)))) {
            mvc.perform(post("/api/v1/positions").contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        assertThat(positions.count()).isEqualTo(2);
    }

    @Test
    void createsSearchesListsAndDeletesEmployees() throws Exception {
        long rh = create("/api/v1/departments", """
                {"name":"RH","costCenterCode":"100"}
                """);
        long technology = create("/api/v1/departments", """
                {"name":"Tecnologia","costCenterCode":"200"}
                """);
        long position = create("/api/v1/positions", """
                {"title":"Analista","level":"Sênior"}
                """);
        String response = mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON)
                        .content(employee("Ana", "ana@example.com", rh, position)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentId").value(rh))
                .andExpect(jsonPath("$.positionId").value(position))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        JsonNode created = json.readTree(response);
        long id = created.get("id").asLong();
        create("/api/v1/employees", employee("Bia", "bia@example.com", technology, position));

        mvc.perform(get("/api/v1/employees")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/v1/employees/search").param("department", "rh"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Ana"))
                .andExpect(jsonPath("$[0].createdAt").value(created.get("createdAt").asText()));
        mvc.perform(get("/api/v1/employees/search").param("department", "Financeiro"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        assertThat(outbox.count()).isEqualTo(2);
        mvc.perform(delete("/api/v1/employees/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/employees/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/employees")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/v1/employees/search").param("department", "rh"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        assertThat(employees.findById(id).orElseThrow().getStatus()).isEqualTo(EmployeeStatus.INACTIVE);
        assertThat(outbox.count()).isEqualTo(3);
        mvc.perform(delete("/api/v1/employees/{id}", 999999)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsUnversionedRoutesAndUnknownVersions() throws Exception {
        long department = create("/api/v1/departments", """
                {"name":"RH","costCenterCode":"100"}
                """);
        long position = create("/api/v1/positions", """
                {"title":"Analista","level":"Pleno"}
                """);
        long employee = create("/api/v1/employees",
                employee("Pessoa Teste", "versionamento@example.com", department, position));

        mvc.perform(get("/employees")).andExpect(status().isNotFound());
        mvc.perform(get("/employees/search").param("department", "RH")).andExpect(status().isNotFound());
        mvc.perform(post("/employees").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/employees/{id}", employee)).andExpect(status().isNotFound());
        mvc.perform(post("/departments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/positions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        assertThat(departments.count()).isEqualTo(1);
        assertThat(positions.count()).isEqualTo(1);
        assertThat(employees.count()).isEqualTo(1);
        assertThat(employees.findById(employee).orElseThrow().getStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(outbox.count()).isEqualTo(1);
        mvc.perform(get("/api/v2/employees")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidInputMissingReferencesAndDuplicateEmail() throws Exception {
        long department = create("/api/v1/departments", """
                {"name":"RH","costCenterCode":"100"}
                """);
        long position = create("/api/v1/positions", """
                {"title":"Analista","level":"Pleno"}
                """);
        mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \",\"costCenterCode\":\"100\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/positions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Analista\",\"level\":\"\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "invalid", department, position))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "ana@example.com", 999999, position))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "ana@example.com", department, 999999))).andExpect(status().isNotFound());
        create("/api/v1/employees", employee("Ana", "ana@example.com", department, position));
        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "ana@example.com", department, position))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/employees/search")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/employees")).andExpect(jsonPath("$", hasSize(1)));
        assertThat(outbox.count()).isEqualTo(1);
    }

    @Test
    void doesNotDeliverEventWhenTransactionRollsBack() {
        Department department = departments.save(new Department("RH", "100"));
        Position position = positions.save(new Position("Analista", "Junior"));
        transactions.executeWithoutResult(transaction -> {
            createEmployee.create("Ana", "ana@example.com", department.getId(), position.getId());
            transaction.setRollbackOnly();
        });
        assertThat(employees.count()).isZero();
        assertThat(outbox.count()).isZero();
        assertThat(history.count()).isZero();
    }

    @Test
    void rollsBackInactivationAndItsEventTogether() {
        Department department = departments.save(new Department("RH", "100"));
        Position position = positions.save(new Position("Analista", "Junior"));
        long id = createEmployee.create("Ana", "ana@example.com", department.getId(), position.getId()).id();
        assertThat(outbox.count()).isEqualTo(1);

        transactions.executeWithoutResult(transaction -> {
            inactivateEmployee.inactivate(id);
            transaction.setRollbackOnly();
        });

        assertThat(employees.findById(id).orElseThrow().getStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(outbox.count()).isEqualTo(1);
    }

    @Test
    void rollsBackCreationWhenOutboxWriteFails() {
        Department department = departments.save(new Department("RH", "100"));
        Position position = positions.save(new Position("Analista", "Junior"));
        doThrow(new IllegalStateException("synthetic outbox failure")).when(outbox).save(any());

        assertThatThrownBy(() -> createEmployee.create("Ana", "ana@example.com", department.getId(), position.getId()))
                .hasRootCauseInstanceOf(IllegalStateException.class);
        assertThat(employees.count()).isZero();
        assertThat(outbox.count()).isZero();
    }

    @Test
    void rollsBackInactivationWhenOutboxWriteFails() {
        Department department = departments.save(new Department("RH", "100"));
        Position position = positions.save(new Position("Analista", "Junior"));
        long id = createEmployee.create("Ana", "ana@example.com", department.getId(), position.getId()).id();
        doThrow(new IllegalStateException("synthetic outbox failure")).when(outbox).save(any());

        assertThatThrownBy(() -> inactivateEmployee.inactivate(id))
                .hasRootCauseInstanceOf(IllegalStateException.class);
        assertThat(employees.findById(id).orElseThrow().getStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(outbox.count()).isEqualTo(1);
    }

    @Test
    void simultaneousInactivationsCreateOneStatusEvent() throws Exception {
        Department department = departments.save(new Department("RH", "100"));
        Position position = positions.save(new Position("Analista", "Junior"));
        long id = createEmployee.create("Ana", "ana@example.com", department.getId(), position.getId()).id();
        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> { start.await(); inactivateEmployee.inactivate(id); return null; });
            Future<?> second = executor.submit(() -> { start.await(); inactivateEmployee.inactivate(id); return null; });
            start.countDown();
            first.get();
            second.get();
        } finally {
            executor.shutdownNow();
        }
        assertThat(employees.findById(id).orElseThrow().getStatus()).isEqualTo(EmployeeStatus.INACTIVE);
        assertThat(outbox.count()).isEqualTo(2);
    }

    private long create(String path, String content) throws Exception {
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(content))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(response);
        return node.get("id").asLong();
    }

    private String employee(String name, String email, long department, long position) throws Exception {
        return json.writeValueAsString(Map.of("name", name, "email", email,
                "departmentId", department, "positionId", position));
    }
}
