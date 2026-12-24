package com.senior.application.employee.interfaces;

public class EmployeeResourceNotFoundException extends RuntimeException {
    public EmployeeResourceNotFoundException() {
        super("Employee resource not found");
    }
}
