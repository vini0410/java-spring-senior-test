package com.senior.infrastructure.configuration;

import com.senior.application.employee.impl.CreateEmployeeService;
import com.senior.application.employee.impl.FindEmployeesService;
import com.senior.application.employee.impl.InactivateEmployeeService;
import com.senior.application.employee.interfaces.CreateEmployee;
import com.senior.application.employee.interfaces.EmployeeQueries;
import com.senior.application.employee.interfaces.EmployeeUnitOfWork;
import com.senior.application.employee.interfaces.FindEmployees;
import com.senior.application.employee.interfaces.InactivateEmployee;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class EmployeeConfiguration {
    @Bean
    CreateEmployee createEmployee(EmployeeUnitOfWork unitOfWork) {
        return new CreateEmployeeService(unitOfWork, Clock.systemUTC());
    }

    @Bean
    FindEmployees findEmployees(EmployeeQueries employees) {
        return new FindEmployeesService(employees);
    }

    @Bean
    InactivateEmployee inactivateEmployee(EmployeeUnitOfWork unitOfWork) {
        return new InactivateEmployeeService(unitOfWork, Clock.systemUTC());
    }
}
