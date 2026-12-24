package com.senior.application.employee.interfaces;

import com.senior.domain.employee.EmployeeEvent;

public interface EmployeeEventPublisher {
    void publish(EmployeeEvent event);
}
