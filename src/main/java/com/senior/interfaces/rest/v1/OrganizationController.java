package com.senior.interfaces.rest.v1;

import java.util.List;

import com.senior.application.department.interfaces.CreateDepartment;
import com.senior.application.employee.impl.OrganizationService;
import com.senior.application.position.interfaces.CreatePosition;
import com.senior.domain.department.Department;
import com.senior.domain.position.Position;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
    private final OrganizationService service;
    private final CreateDepartment createDepartment;
    private final CreatePosition createPosition;

    OrganizationController(OrganizationService service, CreateDepartment createDepartment, CreatePosition createPosition) {
        this.service = service;
        this.createDepartment = createDepartment;
        this.createPosition = createPosition;
    }

    record EmployeeRequest(@NotBlank @Size(max = 255) String name,
                           @NotBlank @Email @Size(max = 255) String email,
                           @NotNull @Positive Long departmentId,
                           @NotNull @Positive Long positionId) {}
    record DepartmentRequest(@NotBlank @Size(max = 255) String name,
                             @NotBlank @Size(max = 255) String costCenterCode) {}
    record DepartmentResponse(Long id, String name, String costCenterCode) {}
    record PositionRequest(@NotBlank @Size(max = 255) String title,
                           @NotBlank @Size(max = 255) String level) {}
    record PositionResponse(Long id, String title, String level) {}

    @GetMapping("/employees")
    List<OrganizationService.EmployeeView> employees() {
        return service.list(null);
    }

    @GetMapping("/employees/search")
    List<OrganizationService.EmployeeView> search(@RequestParam String department) {
        return service.list(department);
    }

    @PostMapping("/employees")
    ResponseEntity<OrganizationService.EmployeeView> createEmployee(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createEmployee(
                request.name(), request.email(), request.departmentId(), request.positionId()));
    }

    @DeleteMapping("/employees/{id}")
    ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        service.deleteEmployee(id);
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
