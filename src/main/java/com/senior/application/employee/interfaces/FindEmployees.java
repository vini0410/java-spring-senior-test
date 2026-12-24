package com.senior.application.employee.interfaces;

import com.senior.domain.employee.Employee;
import java.util.List;

public interface FindEmployees {
    List<Employee> list(String department);
}
