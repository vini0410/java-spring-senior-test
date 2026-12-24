package com.senior.application.department.impl;

import com.senior.application.department.interfaces.CreateDepartment;
import com.senior.application.department.interfaces.DepartmentStore;
import com.senior.domain.department.Department;

public class CreateDepartmentService implements CreateDepartment {
    private final DepartmentStore departments;

    public CreateDepartmentService(DepartmentStore departments) {
        this.departments = departments;
    }

    @Override
    public Department create(String name, String costCenterCode) {
        return departments.save(new Department(null, name, costCenterCode));
    }
}
