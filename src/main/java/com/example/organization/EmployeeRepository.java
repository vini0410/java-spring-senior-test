package com.example.organization;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByDepartmentNameIgnoreCase(String name);
}
