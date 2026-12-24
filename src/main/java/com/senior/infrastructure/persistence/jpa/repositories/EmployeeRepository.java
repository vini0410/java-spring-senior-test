package com.senior.infrastructure.persistence.jpa.repositories;

import java.util.List;
import java.util.Optional;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.infrastructure.persistence.jpa.entities.Employee;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByStatus(EmployeeStatus status);
    List<Employee> findByDepartmentNameIgnoreCaseAndStatus(String name, EmployeeStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findByIdForUpdate(@Param("id") Long id);
}
