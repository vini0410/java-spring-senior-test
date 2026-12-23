package com.senior.application.employee;

import java.time.Instant;
import java.util.List;

import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.infrastructure.persistence.jpa.Department;
import com.senior.infrastructure.persistence.jpa.DepartmentRepository;
import com.senior.infrastructure.persistence.jpa.Employee;
import com.senior.infrastructure.persistence.jpa.EmployeeRepository;
import com.senior.infrastructure.persistence.jpa.Position;
import com.senior.infrastructure.persistence.jpa.PositionRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrganizationService {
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

    public record EmployeeView(Long id, String name, String email, Long departmentId, Long positionId,
                               Instant createdAt, String status) {
        static EmployeeView from(Employee employee) {
            return new EmployeeView(employee.getId(), employee.getName(), employee.getEmail(),
                    employee.getDepartment().getId(), employee.getPosition().getId(),
                    employee.getCreatedAt(), employee.getStatus().name());
        }
    }

    public record DepartmentView(Long id, String name, String costCenterCode) {}
    public record PositionView(Long id, String title, String level) {}

    @Transactional
    public DepartmentView createDepartment(String name, String costCenterCode) {
        Department department = departments.save(new Department(name, costCenterCode));
        return new DepartmentView(department.getId(), department.getName(), department.getCostCenterCode());
    }

    @Transactional
    public PositionView createPosition(String title, String level) {
        Position position = positions.save(new Position(title, level));
        return new PositionView(position.getId(), position.getTitle(), position.getLevel());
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
