package com.senior.application.employee.interfaces;

import com.senior.domain.employee.Employee;
import com.senior.domain.employee.EmployeeEvent;
import java.util.Optional;

public interface EmployeeTransaction {
    void requireDepartment(Long id);
    void requirePosition(Long id);
    Employee insert(Employee employee);
    Optional<Employee> findForUpdate(Long id);
    void updateStatus(Employee employee);
    void addEvent(EmployeeEvent event);
}
