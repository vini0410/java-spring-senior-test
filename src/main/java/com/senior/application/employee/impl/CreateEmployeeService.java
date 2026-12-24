package com.senior.application.employee.impl;

import com.senior.application.employee.interfaces.CreateEmployee;
import com.senior.application.employee.interfaces.EmployeeUnitOfWork;
import com.senior.domain.employee.Employee;
import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.domain.employee.EmployeeStatus;
import java.time.Clock;
import java.time.temporal.ChronoUnit;

public class CreateEmployeeService implements CreateEmployee {
    private final EmployeeUnitOfWork unitOfWork;
    private final Clock clock;

    public CreateEmployeeService(EmployeeUnitOfWork unitOfWork, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public Employee create(String name, String email, Long departmentId, Long positionId) {
        return unitOfWork.execute(transaction -> {
            transaction.requireDepartment(departmentId);
            transaction.requirePosition(positionId);
            Employee employee = transaction.insert(Employee.fromValues(null, name, email, departmentId, positionId,
                    clock.instant().truncatedTo(ChronoUnit.MICROS), EmployeeStatus.ACTIVE));
            transaction.addEvent(new EmployeeCreatedEvent(employee.id(), employee.createdAt()));
            return employee;
        });
    }
}
