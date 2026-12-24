package com.senior.infrastructure.persistence.jpa.entities;

import java.time.Instant;
import com.senior.domain.employee.EmployeeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "employees")
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true)
    private String email;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "position_id", nullable = false)
    private Position position;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmployeeStatus status;

    protected Employee() {}

    public Employee(com.senior.domain.employee.Employee employee, Department department, Position position) {
        this.name = employee.name().value();
        this.email = employee.email().value();
        this.department = department;
        this.position = position;
        this.createdAt = employee.createdAt();
        this.status = employee.status();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Department getDepartment() { return department; }
    public Position getPosition() { return position; }
    public Instant getCreatedAt() { return createdAt; }
    public EmployeeStatus getStatus() { return status; }

    public void updateStatus(EmployeeStatus status) {
        this.status = status;
    }
}
