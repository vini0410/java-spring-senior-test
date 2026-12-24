package com.senior.infrastructure.configuration;

import com.senior.application.department.impl.CreateDepartmentService;
import com.senior.application.department.interfaces.CreateDepartment;
import com.senior.application.department.interfaces.DepartmentStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class DepartmentConfiguration {
    @Bean
    CreateDepartment createDepartment(DepartmentStore departments) {
        return new CreateDepartmentService(departments);
    }
}
