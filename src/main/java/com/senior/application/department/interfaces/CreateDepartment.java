package com.senior.application.department.interfaces;

import com.senior.domain.department.Department;

public interface CreateDepartment {
    Department create(String name, String costCenterCode);
}
