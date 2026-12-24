package com.senior.interfaces.rest.v1;

import com.senior.domain.employee.Employee;
import com.senior.domain.employee.EmployeeStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

final class OrganizationDtos {
    private OrganizationDtos() {}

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
}
