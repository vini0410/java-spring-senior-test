package com.senior.infrastructure.persistence.jpa.stores;

import com.senior.application.employee.interfaces.EmployeeQueries;
import com.senior.application.employee.interfaces.EmployeeResourceNotFoundException;
import com.senior.application.employee.interfaces.EmployeeTransaction;
import com.senior.application.employee.interfaces.EmployeeUnitOfWork;
import com.senior.domain.employee.Employee;
import com.senior.domain.employee.EmployeeEvent;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.infrastructure.events.outbox.OutboxEvent;
import com.senior.infrastructure.events.outbox.OutboxEventRepository;
import com.senior.infrastructure.persistence.jpa.repositories.DepartmentRepository;
import com.senior.infrastructure.persistence.jpa.repositories.EmployeeRepository;
import com.senior.infrastructure.persistence.jpa.repositories.PositionRepository;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaEmployeeStore implements EmployeeUnitOfWork, EmployeeQueries {
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final PositionRepository positions;
    private final OutboxEventRepository events;

    public JpaEmployeeStore(EmployeeRepository employees, DepartmentRepository departments,
                            PositionRepository positions, OutboxEventRepository events) {
        this.employees = employees;
        this.departments = departments;
        this.positions = positions;
        this.events = events;
    }

    @Override
    @Transactional
    public <T> T execute(Function<EmployeeTransaction, T> operation) {
        return operation.apply(new JpaEmployeeTransaction());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Employee> findActive(String department) {
        return (department == null ? employees.findByStatus(EmployeeStatus.ACTIVE)
                : employees.findByDepartmentNameIgnoreCaseAndStatus(department, EmployeeStatus.ACTIVE))
                .stream().map(JpaEmployeeStore::toDomain).toList();
    }

    private static Employee toDomain(com.senior.infrastructure.persistence.jpa.entities.Employee employee) {
        return Employee.fromValues(employee.getId(), employee.getName(), employee.getEmail(),
                employee.getDepartment().getId(), employee.getPosition().getId(),
                employee.getCreatedAt(), employee.getStatus());
    }

    private class JpaEmployeeTransaction implements EmployeeTransaction {
        @Override
        public void requireDepartment(Long id) {
            if (!departments.existsById(id)) throw new EmployeeResourceNotFoundException();
        }

        @Override
        public void requirePosition(Long id) {
            if (!positions.existsById(id)) throw new EmployeeResourceNotFoundException();
        }

        @Override
        public Employee insert(Employee employee) {
            var entity = new com.senior.infrastructure.persistence.jpa.entities.Employee(employee,
                    departments.getReferenceById(employee.departmentId().value()),
                    positions.getReferenceById(employee.positionId().value()));
            return toDomain(employees.saveAndFlush(entity));
        }

        @Override
        public Optional<Employee> findForUpdate(Long id) {
            return employees.findByIdForUpdate(id).map(JpaEmployeeStore::toDomain);
        }

        @Override
        public void updateStatus(Employee employee) {
            employees.getReferenceById(employee.id()).updateStatus(employee.status());
        }

        @Override
        public void addEvent(EmployeeEvent event) {
            events.save(new OutboxEvent(event));
        }
    }
}
