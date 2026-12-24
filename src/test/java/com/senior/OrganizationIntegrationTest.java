package com.senior;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.senior.application.employee.impl.OrganizationService;
import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.infrastructure.events.consumer.EmployeeEventListener;
import com.senior.infrastructure.persistence.jpa.Department;
import com.senior.infrastructure.persistence.jpa.DepartmentRepository;
import com.senior.infrastructure.persistence.jpa.EmployeeRepository;
import com.senior.infrastructure.persistence.jpa.Position;
import com.senior.infrastructure.persistence.jpa.PositionRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
class OrganizationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EmployeeRepository employees;
    @Autowired DepartmentRepository departments;
    @Autowired PositionRepository positions;
    @Autowired OrganizationService service;
    @Autowired TransactionTemplate transactions;
    @SpyBean EmployeeEventListener listener;

    @BeforeEach
    void clean() {
        employees.deleteAll();
        departments.deleteAll();
        positions.deleteAll();
    }

    @Test
    void createsDepartmentAndPositionWithUnchangedResponseFields() throws Exception {
        mvc.perform(post("/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"RH\",\"costCenterCode\":\"100\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("RH"))
                .andExpect(jsonPath("$.costCenterCode").value("100"))
                .andExpect(jsonPath("$.*", hasSize(3)));
        mvc.perform(post("/positions").contentType(MediaType.APPLICATION_JSON)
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
        String created = mvc.perform(post("/departments").contentType(MediaType.APPLICATION_JSON)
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
            mvc.perform(post("/departments").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(departments.count()).isEqualTo(1);
    }

    @Test
    void allowsDuplicateDepartmentValuesWithoutNormalization() throws Exception {
        String body = "{\"name\":\" RH \",\"costCenterCode\":\" 100 \"}";
        long first = create("/departments", body);
        long second = create("/departments", body);

        assertThat(first).isNotEqualTo(second);
        assertThat(departments.findById(second).orElseThrow().getName()).isEqualTo(" RH ");
        assertThat(departments.findById(second).orElseThrow().getCostCenterCode()).isEqualTo(" 100 ");
    }

    @Test
    void preservesWhitespaceAcceptedByExistingValidation() throws Exception {
        String body = json.writeValueAsString(Map.of("name", "\u2003", "costCenterCode", "\u2003"));
        long id = create("/departments", body);

        assertThat(departments.findById(id).orElseThrow().getName()).isEqualTo("\u2003");
    }

    @Test
    void validatesPositionFieldsAndPreservesValuesAndDuplicates() throws Exception {
        String maximum = "x".repeat(255);
        String tooLong = "x".repeat(256);
        String body = json.writeValueAsString(Map.of("title", maximum, "level", "\u2003"));
        long first = create("/positions", body);
        long second = create("/positions", body);
        assertThat(first).isNotEqualTo(second);
        assertThat(positions.findById(first).orElseThrow().getTitle()).isEqualTo(maximum);
        assertThat(positions.findById(first).orElseThrow().getLevel()).isEqualTo("\u2003");

        for (String invalid : List.of(
                "{\"level\":\"Pleno\"}", "{\"title\":\"Analista\"}",
                "{\"title\":\" \",\"level\":\"Pleno\"}", "{\"title\":\"Analista\",\"level\":\" \"}",
                json.writeValueAsString(Map.of("title", tooLong, "level", "Pleno")),
                json.writeValueAsString(Map.of("title", "Analista", "level", tooLong)))) {
            mvc.perform(post("/positions").contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        assertThat(positions.count()).isEqualTo(2);
    }

    @Test
    void createsSearchesListsAndDeletesEmployees() throws Exception {
        long rh = create("/departments", """
                {"name":"RH","costCenterCode":"100"}
                """);
        long technology = create("/departments", """
                {"name":"Tecnologia","costCenterCode":"200"}
                """);
        long position = create("/positions", """
                {"title":"Analista","level":"Sênior"}
                """);
        String response = mvc.perform(post("/employees").contentType(MediaType.APPLICATION_JSON)
                        .content(employee("Ana", "ana@example.com", rh, position)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentId").value(rh))
                .andExpect(jsonPath("$.positionId").value(position))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        JsonNode created = json.readTree(response);
        long id = created.get("id").asLong();
        create("/employees", employee("Bia", "bia@example.com", technology, position));

        mvc.perform(get("/employees")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/employees/search").param("department", "rh"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Ana"))
                .andExpect(jsonPath("$[0].createdAt").value(created.get("createdAt").asText()));
        mvc.perform(get("/employees/search").param("department", "Financeiro"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        verify(listener, timeout(5000).times(2)).onEmployeeCreated(any(EmployeeCreatedEvent.class));
        mvc.perform(delete("/employees/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(delete("/employees/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/employees")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void rejectsInvalidInputMissingReferencesAndDuplicateEmail() throws Exception {
        long department = create("/departments", """
                {"name":"RH","costCenterCode":"100"}
                """);
        long position = create("/positions", """
                {"title":"Analista","level":"Pleno"}
                """);
        mvc.perform(post("/departments").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \",\"costCenterCode\":\"100\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/positions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Analista\",\"level\":\"\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "invalid", department, position))).andExpect(status().isBadRequest());
        mvc.perform(post("/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "ana@example.com", 999999, position))).andExpect(status().isNotFound());
        mvc.perform(post("/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "ana@example.com", department, 999999))).andExpect(status().isNotFound());
        create("/employees", employee("Ana", "ana@example.com", department, position));
        mvc.perform(post("/employees").contentType(MediaType.APPLICATION_JSON)
                .content(employee("Ana", "ana@example.com", department, position))).andExpect(status().isConflict());
        mvc.perform(get("/employees/search")).andExpect(status().isBadRequest());
        mvc.perform(get("/employees")).andExpect(jsonPath("$", hasSize(1)));
        verify(listener, timeout(5000).times(1)).onEmployeeCreated(any(EmployeeCreatedEvent.class));
    }

    @Test
    void doesNotDeliverEventWhenTransactionRollsBack() {
        Department department = departments.save(new Department("RH", "100"));
        Position position = positions.save(new Position("Analista", "Junior"));
        transactions.executeWithoutResult(transaction -> {
            service.createEmployee("Ana", "ana@example.com", department.getId(), position.getId());
            transaction.setRollbackOnly();
        });
        verify(listener, after(300).never()).onEmployeeCreated(any(EmployeeCreatedEvent.class));
        org.assertj.core.api.Assertions.assertThat(employees.count()).isZero();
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
