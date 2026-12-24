package com.senior.infrastructure.persistence.jpa.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;

@Entity
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String costCenterCode;

    protected Department() {}

    public Department(String name, String costCenterCode) {
        this.name = name;
        this.costCenterCode = costCenterCode;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCostCenterCode() { return costCenterCode; }
}
