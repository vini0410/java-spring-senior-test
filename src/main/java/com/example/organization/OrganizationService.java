package com.example.organization;

import java.time.Instant;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class OrganizationService {
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final PositionRepository positions;
    private final ApplicationEventPublisher events;

    OrganizationService(EmployeeRepository employees, DepartmentRepository departments,
                        PositionRepository positions, ApplicationEventPublisher events) {
        this.employees = employees;
        this.departments = departments;
        this.positions = positions;
        this.events = events;
    }

    record EmployeeView(Long id, String name, String email, Long departmentId, Long positionId,
                        Instant createdAt, Employee.Status status) {
        static EmployeeView from(Employee employee) {
            return new EmployeeView(employee.getId(), employee.getName(), employee.getEmail(),
                    employee.getDepartment().getId(), employee.getPosition().getId(),
                    employee.getCreatedAt(), employee.getStatus());
        }
    }

    @Transactional(readOnly = true)
    public List<EmployeeView> list(String department) {
        return (department == null ? employees.findAll() : employees.findByDepartmentNameIgnoreCase(department))
                .stream().map(EmployeeView::from).toList();
    }

    @Transactional
    public EmployeeView createEmployee(String name, String email, Long departmentId, Long positionId) {
        Department department = departments.findById(departmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        Position position = positions.findById(positionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Position not found"));
        Employee employee = employees.saveAndFlush(new Employee(name, email, department, position));
        EmployeeView result = EmployeeView.from(employee);
        events.publishEvent(new EmployeeCreatedEvent(result.id(), result.name(), result.email(),
                result.departmentId(), result.positionId(), result.createdAt()));
        return result;
    }

    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = employees.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        employees.delete(employee);
    }
}
