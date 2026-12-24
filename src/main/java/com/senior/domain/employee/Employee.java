package com.senior.domain.employee;

import com.senior.domain.department.DepartmentId;
import com.senior.domain.position.PositionId;
import java.time.Instant;

public record Employee(Long id, EmployeeName name, Email email, DepartmentId departmentId, PositionId positionId,
                       Instant createdAt, EmployeeStatus status) {
    public Employee {
        if (name == null || email == null || departmentId == null || positionId == null
                || createdAt == null || status == null) {
            throw new IllegalArgumentException("Invalid employee references or state");
        }
    }

    public static Employee fromValues(Long id, String name, String email, Long departmentId, Long positionId,
                                      Instant createdAt, EmployeeStatus status) {
        return new Employee(id, new EmployeeName(name), new Email(email), new DepartmentId(departmentId),
                new PositionId(positionId), createdAt, status);
    }

    public Employee inactivate() {
        if (status == EmployeeStatus.INACTIVE) return this;
        return new Employee(id, name, email, departmentId, positionId, createdAt, EmployeeStatus.INACTIVE);
    }
}
