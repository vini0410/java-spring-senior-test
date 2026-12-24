package com.senior.infrastructure.persistence.jpa.stores;

import com.senior.application.position.interfaces.PositionStore;
import com.senior.domain.position.Position;
import com.senior.infrastructure.persistence.jpa.repositories.PositionRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaPositionStore implements PositionStore {
    private final PositionRepository positions;

    public JpaPositionStore(PositionRepository positions) {
        this.positions = positions;
    }

    @Override
    @Transactional
    public Position save(Position position) {
        com.senior.infrastructure.persistence.jpa.entities.Position saved = positions.save(
                new com.senior.infrastructure.persistence.jpa.entities.Position(position.title(), position.level()));
        return new Position(saved.getId(), saved.getTitle(), saved.getLevel());
    }
}
