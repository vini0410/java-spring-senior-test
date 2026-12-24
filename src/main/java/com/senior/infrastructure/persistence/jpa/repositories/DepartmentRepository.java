package com.senior.infrastructure.persistence.jpa.repositories;

import com.senior.infrastructure.persistence.jpa.entities.Department;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {}
