package com.senior.application.employee.interfaces;

import com.senior.domain.employee.Employee;

public interface CreateEmployee {
    Employee create(String name, String email, Long departmentId, Long positionId);
}
