package com.senior.interfaces.rest.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"outbox.polling.enabled=false", "spring.kafka.listener.auto-startup=false"})
@AutoConfigureMockMvc
class OpenApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void exposesBusinessRoutesAndTheirResponses() throws Exception {
        JsonNode doc = json.readTree(mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(doc.path("openapi").asText()).startsWith("3.");
        assertResponses(doc, "/api/v1/employees", "get", "200", "500");
        assertResponses(doc, "/api/v1/employees", "post", "201", "400", "404", "409", "500");
        assertResponses(doc, "/api/v1/employees/search", "get", "200", "400", "500");
        assertResponses(doc, "/api/v1/employees/{id}", "delete", "204", "400", "404", "500");
        assertResponses(doc, "/api/v1/departments", "post", "201", "400", "409", "500");
        assertResponses(doc, "/api/v1/positions", "post", "201", "400", "409", "500");
        for (String legacy : new String[] {"/employees", "/employees/search", "/employees/{id}",
                "/departments", "/positions"}) {
            assertThat(doc.path("paths").has(legacy)).as("unversioned path %s", legacy).isFalse();
        }

        JsonNode schemas = doc.path("components").path("schemas");
        JsonNode request = schemas.path("EmployeeRequest");
        assertThat(strings(request.path("required"))).containsExactlyInAnyOrder(
                "name", "email", "departmentId", "positionId");
        assertThat(strings(schemas.path("DepartmentRequest").path("required")))
                .containsExactlyInAnyOrder("name", "costCenterCode");
        assertThat(strings(schemas.path("PositionRequest").path("required")))
                .containsExactlyInAnyOrder("title", "level");
        assertThat(request.path("properties").path("name").path("maxLength").asInt()).isEqualTo(255);
        assertThat(request.path("properties").path("email").path("format").asText()).isEqualTo("email");
        assertThat(schemas.path("ApiError").path("properties").fieldNames())
                .toIterable().containsExactlyInAnyOrder("status", "error", "message");
        assertThat(schemas.path("EmployeeResponse").path("properties").fieldNames()).toIterable()
                .containsExactlyInAnyOrder("id", "name", "email", "departmentId", "positionId", "createdAt", "status");
        assertThat(doc.path("paths").path("/api/v1/employees/search").path("get").path("parameters").get(0)
                .path("required").asBoolean()).isTrue();
        assertThat(doc.at("/paths/~1api~1v1~1employees/get/responses/200/content/application~1json/schema/type").asText())
                .isEqualTo("array");
        assertThat(doc.at("/paths/~1api~1v1~1employees/post/responses/201/content/application~1json/schema/$ref").asText())
                .isEqualTo("#/components/schemas/EmployeeResponse");
        assertThat(doc.at("/paths/~1api~1v1~1departments/post/responses/201/content/application~1json/schema/$ref").asText())
                .isEqualTo("#/components/schemas/DepartmentResponse");
        assertThat(doc.at("/paths/~1api~1v1~1positions/post/responses/201/content/application~1json/schema/$ref").asText())
                .isEqualTo("#/components/schemas/PositionResponse");
        assertThat(doc.at("/paths/~1api~1v1~1employees/post/responses/409/content/application~1json/schema/$ref").asText())
                .isEqualTo("#/components/schemas/ApiError");
        assertThat(doc.at("/paths/~1api~1v1~1employees~1{id}/delete/responses/204/content").isMissingNode()).isTrue();
    }

    @Test
    void exposesSwaggerUiAndYaml() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs.yaml")).andExpect(status().isOk());
    }

    private void assertResponses(JsonNode doc, String path, String method, String... codes) {
        JsonNode responses = doc.path("paths").path(path).path(method).path("responses");
        for (String code : codes) {
            assertThat(responses.has(code)).as("%s %s response %s", method, path, code).isTrue();
        }
        assertThat(responses.has("200")).as("%s %s unexpected 200", method, path)
                .isEqualTo(Set.of(codes).contains("200"));
    }

    private Set<String> strings(JsonNode array) {
        return StreamSupport.stream(array.spliterator(), false).map(JsonNode::asText).collect(Collectors.toSet());
    }
}
