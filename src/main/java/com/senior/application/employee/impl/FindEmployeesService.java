package com.senior.application.employee.impl;

import com.senior.application.employee.interfaces.EmployeeQueries;
import com.senior.application.employee.interfaces.FindEmployees;
import com.senior.domain.employee.Employee;
import java.util.List;

public class FindEmployeesService implements FindEmployees {
    private final EmployeeQueries employees;

    public FindEmployeesService(EmployeeQueries employees) {
        this.employees = employees;
    }

    @Override
    public List<Employee> list(String department) {
        return employees.findActive(department);
    }
}
