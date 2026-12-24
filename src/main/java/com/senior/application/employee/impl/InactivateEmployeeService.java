package com.senior.application.employee.impl;

import com.senior.application.employee.interfaces.EmployeeResourceNotFoundException;
import com.senior.application.employee.interfaces.EmployeeUnitOfWork;
import com.senior.application.employee.interfaces.InactivateEmployee;
import com.senior.domain.employee.Employee;
import com.senior.domain.employee.EmployeeStatusChangedEvent;
import java.time.Clock;

public class InactivateEmployeeService implements InactivateEmployee {
    private final EmployeeUnitOfWork unitOfWork;
    private final Clock clock;

    public InactivateEmployeeService(EmployeeUnitOfWork unitOfWork, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public void inactivate(Long id) {
        unitOfWork.execute(transaction -> {
            Employee original = transaction.findForUpdate(id).orElseThrow(EmployeeResourceNotFoundException::new);
            Employee updated = original.inactivate();
            if (updated != original) {
                transaction.updateStatus(updated);
                transaction.addEvent(new EmployeeStatusChangedEvent(id, clock.instant(), original.status(), updated.status()));
            }
            return null;
        });
    }
}
