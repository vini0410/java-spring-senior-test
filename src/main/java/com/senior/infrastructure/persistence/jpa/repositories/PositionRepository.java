package com.senior.infrastructure.persistence.jpa.repositories;

import com.senior.infrastructure.persistence.jpa.entities.Position;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PositionRepository extends JpaRepository<Position, Long> {}
