package com.senior.interfaces.rest.v1;

import java.util.List;

import com.senior.application.department.interfaces.CreateDepartment;
import com.senior.application.employee.interfaces.CreateEmployee;
import com.senior.application.employee.interfaces.FindEmployees;
import com.senior.application.employee.interfaces.InactivateEmployee;
import com.senior.application.position.interfaces.CreatePosition;
import com.senior.domain.department.Department;
import com.senior.domain.employee.Employee;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.domain.position.Position;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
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

    record EmployeeRequest(@NotBlank @Size(max = 255) String name,
                           @NotBlank @Email @Size(max = 255) String email,
                           @NotNull @Positive Long departmentId,
                           @NotNull @Positive Long positionId) {}
    record EmployeeResponse(Long id, String name, String email, Long departmentId, Long positionId,
                            Instant createdAt, EmployeeStatus status) {
        static EmployeeResponse from(Employee employee) {
            return new EmployeeResponse(employee.id(), employee.name().value(), employee.email().value(),
                    employee.departmentId().value(), employee.positionId().value(), employee.createdAt(), employee.status());
        }
    }
    record DepartmentRequest(@NotBlank @Size(max = 255) String name,
                             @NotBlank @Size(max = 255) String costCenterCode) {}
    record DepartmentResponse(Long id, String name, String costCenterCode) {}
    record PositionRequest(@NotBlank @Size(max = 255) String title,
                           @NotBlank @Size(max = 255) String level) {}
    record PositionResponse(Long id, String title, String level) {}

    @GetMapping("/employees")
    List<EmployeeResponse> employees() {
        return findEmployees.list(null).stream().map(EmployeeResponse::from).toList();
    }

    @GetMapping("/employees/search")
    List<EmployeeResponse> search(@RequestParam String department) {
        return findEmployees.list(department).stream().map(EmployeeResponse::from).toList();
    }

    @PostMapping("/employees")
    ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(EmployeeResponse.from(createEmployee.create(
                request.name(), request.email(), request.departmentId(), request.positionId())));
    }

    @DeleteMapping("/employees/{id}")
    ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        inactivateEmployee.inactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/departments")
    ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        Department department = createDepartment.create(request.name(), request.costCenterCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new DepartmentResponse(department.id(), department.name(), department.costCenterCode()));
    }

    @PostMapping("/positions")
    ResponseEntity<PositionResponse> createPosition(@Valid @RequestBody PositionRequest request) {
        Position position = createPosition.create(request.title(), request.level());
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new PositionResponse(position.id(), position.title(), position.level()));
    }

}
