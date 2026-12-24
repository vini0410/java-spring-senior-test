package com.senior.interfaces.rest.v1;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.senior.application.department.interfaces.CreateDepartment;
import com.senior.application.employee.interfaces.CreateEmployee;
import com.senior.application.employee.interfaces.EmployeeResourceNotFoundException;
import com.senior.application.employee.interfaces.FindEmployees;
import com.senior.application.employee.interfaces.InactivateEmployee;
import com.senior.application.position.interfaces.CreatePosition;
import com.senior.infrastructure.web.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.server.ResponseStatusException;

class ApiExceptionHandlerTest {
    private final CreateDepartment department = mock(CreateDepartment.class);
    private final InactivateEmployee inactivate = mock(InactivateEmployee.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(
                        new OrganizationController(mock(CreateEmployee.class), mock(FindEmployees.class),
                                inactivate, department, mock(CreatePosition.class)))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void returnsStandardBadRequestForValidationAndMalformedJson() throws Exception {
        for (String body : new String[]{"{\"costCenterCode\":\"100\"}", "{invalid"}) {
            mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("Bad Request"))
                    .andExpect(jsonPath("$.message").value("Requisição inválida."));
        }
        mvc.perform(get("/api/v1/employees/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Requisição inválida."));
    }

    @Test
    void hidesDetailsInNotFoundAndUnexpectedErrors() throws Exception {
        doThrow(new EmployeeResourceNotFoundException()).when(inactivate).inactivate(12L);
        mvc.perform(delete("/api/v1/employees/12"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Recurso não encontrado."))
                .andExpect(content().string(not(containsString("synthetic-secret"))));

        when(department.create(anyString(), anyString()))
                .thenThrow(new IllegalStateException("synthetic-secret"));
        mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"RH\",\"costCenterCode\":\"100\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Erro interno do servidor."))
                .andExpect(content().string(not(containsString("synthetic-secret"))));
    }

    @Test
    void preservesFrameworkStatusAndAllowHeader() throws Exception {
        mvc.perform(get("/api/v1/departments"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.message").value("Método não permitido."));
        mvc.perform(post("/api/v1/departments").contentType(MediaType.TEXT_PLAIN).content("invalid"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("Tipo de conteúdo não suportado."));
        mvc.perform(get("/api/v1/employees").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Formato de resposta não aceito."));
    }

    @Test
    void preservesAnnotatedStatusWithoutExposingReason() throws Exception {
        when(department.create(anyString(), anyString())).thenThrow(new AnnotatedFailure());
        mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"RH\",\"costCenterCode\":\"100\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value("Muitas requisições."))
                .andExpect(content().string(not(containsString("synthetic-secret"))));
    }

    @Test
    void preservesErrorResponseStatusWithoutExposingReason() throws Exception {
        when(department.create(anyString(), anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "synthetic-secret"));
        mvc.perform(post("/api/v1/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"RH\",\"costCenterCode\":\"100\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Erro de comunicação com serviço externo."))
                .andExpect(content().string(not(containsString("synthetic-secret"))));
    }

    @Test
    void doesNotReplaceAnAlreadyCommittedResponse() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.flushBuffer();
        ServletWebRequest request = new ServletWebRequest(new MockHttpServletRequest(), response);
        assertThat(new ExposedHandler().handle(request)).isNull();
    }

    private static class ExposedHandler extends ApiExceptionHandler {
        ResponseEntity<Object> handle(ServletWebRequest request) {
            return handleExceptionInternal(new IllegalArgumentException(), null, HttpHeaders.EMPTY,
                    HttpStatus.BAD_REQUEST, request);
        }
    }

    @ResponseStatus(value = HttpStatus.TOO_MANY_REQUESTS, reason = "synthetic-secret")
    private static class AnnotatedFailure extends RuntimeException {}
}
