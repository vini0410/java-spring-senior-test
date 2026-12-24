package com.senior.application.employee.interfaces;

import java.util.function.Function;

public interface EmployeeUnitOfWork {
    <T> T execute(Function<EmployeeTransaction, T> operation);
}
