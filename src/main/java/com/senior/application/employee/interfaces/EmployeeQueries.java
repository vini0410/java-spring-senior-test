package com.senior.application.employee.interfaces;

import com.senior.domain.employee.Employee;
import java.util.List;

public interface EmployeeQueries {
    List<Employee> findActive(String department);
}
