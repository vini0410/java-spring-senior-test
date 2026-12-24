package com.senior.infrastructure.events.consumer;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeHistoryRepository extends JpaRepository<EmployeeHistory, String> {}
