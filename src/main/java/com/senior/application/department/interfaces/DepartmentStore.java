package com.senior.application.department.interfaces;

import com.senior.domain.department.Department;

public interface DepartmentStore {
    Department save(Department department);
}
