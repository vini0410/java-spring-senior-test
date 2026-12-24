package com.senior.infrastructure.persistence.jpa.stores;

import com.senior.application.department.interfaces.DepartmentStore;
import com.senior.domain.department.Department;
import com.senior.infrastructure.persistence.jpa.repositories.DepartmentRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaDepartmentStore implements DepartmentStore {
    private final DepartmentRepository departments;

    public JpaDepartmentStore(DepartmentRepository departments) {
        this.departments = departments;
    }

    @Override
    @Transactional
    public Department save(Department department) {
        com.senior.infrastructure.persistence.jpa.entities.Department saved = departments.save(
                new com.senior.infrastructure.persistence.jpa.entities.Department(
                        department.name(), department.costCenterCode()));
        return new Department(saved.getId(), saved.getName(), saved.getCostCenterCode());
    }
}
