package com.senior.interfaces.rest.v1;

import java.util.List;

import com.senior.application.department.interfaces.CreateDepartment;
import com.senior.application.employee.interfaces.CreateEmployee;
import com.senior.application.employee.interfaces.FindEmployees;
import com.senior.application.employee.interfaces.InactivateEmployee;
import com.senior.application.position.interfaces.CreatePosition;
import com.senior.domain.department.Department;
import com.senior.domain.position.Position;
import com.senior.infrastructure.web.ApiError;
import com.senior.interfaces.rest.v1.OrganizationDtos.DepartmentRequest;
import com.senior.interfaces.rest.v1.OrganizationDtos.DepartmentResponse;
import com.senior.interfaces.rest.v1.OrganizationDtos.EmployeeRequest;
import com.senior.interfaces.rest.v1.OrganizationDtos.EmployeeResponse;
import com.senior.interfaces.rest.v1.OrganizationDtos.PositionRequest;
import com.senior.interfaces.rest.v1.OrganizationDtos.PositionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class OrganizationController {
    private final CreateEmployee createEmployee;
    private final FindEmployees findEmployees;
    private final InactivateEmployee inactivateEmployee;
    private final CreateDepartment createDepartment;
    private final CreatePosition createPosition;

    OrganizationController(CreateEmployee createEmployee, FindEmployees findEmployees,
                           InactivateEmployee inactivateEmployee, CreateDepartment createDepartment,
                           CreatePosition createPosition) {
        this.createEmployee = createEmployee;
        this.findEmployees = findEmployees;
        this.inactivateEmployee = inactivateEmployee;
        this.createDepartment = createDepartment;
        this.createPosition = createPosition;
    }

    @Operation(summary = "Lista colaboradores ativos")
    @ApiResponse(responseCode = "200", description = "Lista de colaboradores ativos",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = EmployeeResponse.class))))
    @ApiResponse(responseCode = "500", description = "Erro interno",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/employees")
    List<EmployeeResponse> employees() {
        return findEmployees.list(null).stream().map(EmployeeResponse::from).toList();
    }

    @Operation(summary = "Pesquisa colaboradores ativos pelo nome exato do departamento",
            description = "A comparação não distingue maiúsculas de minúsculas.")
    @ApiResponse(responseCode = "200", description = "Colaboradores encontrados",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = EmployeeResponse.class))))
    @ApiResponse(responseCode = "400", description = "Parâmetro obrigatório ausente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Erro interno",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/employees/search")
    List<EmployeeResponse> search(@RequestParam String department) {
        return findEmployees.list(department).stream().map(EmployeeResponse::from).toList();
    }

    @Operation(summary = "Cadastra colaborador ativo")
    @ApiResponse(responseCode = "201", description = "Colaborador criado",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = EmployeeResponse.class)))
    @ApiResponse(responseCode = "400", description = "Entrada inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Departamento ou cargo inexistente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Conflito de dados, como e-mail duplicado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Erro interno",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/employees")
    ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(EmployeeResponse.from(createEmployee.create(
                request.name(), request.email(), request.departmentId(), request.positionId())));
    }

    @Operation(summary = "Inativa colaborador",
            description = "A operação é idempotente: repetir a inativação retorna 204.")
    @ApiResponse(responseCode = "204", description = "Colaborador inativado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Identificador inválido",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Colaborador inexistente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Erro interno",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @DeleteMapping("/employees/{id}")
    ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        inactivateEmployee.inactivate(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cadastra departamento")
    @ApiResponse(responseCode = "201", description = "Departamento criado",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = DepartmentResponse.class)))
    @ApiResponse(responseCode = "400", description = "Entrada inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Conflito de dados",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Erro interno",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/departments")
    ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        Department department = createDepartment.create(request.name(), request.costCenterCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new DepartmentResponse(department.id(), department.name(), department.costCenterCode()));
    }

    @Operation(summary = "Cadastra cargo")
    @ApiResponse(responseCode = "201", description = "Cargo criado",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = PositionResponse.class)))
    @ApiResponse(responseCode = "400", description = "Entrada inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Conflito de dados",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Erro interno",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/positions")
    ResponseEntity<PositionResponse> createPosition(@Valid @RequestBody PositionRequest request) {
        Position position = createPosition.create(request.title(), request.level());
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new PositionResponse(position.id(), position.title(), position.level()));
    }

}
