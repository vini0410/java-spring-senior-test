package com.senior.application.position.impl;

import com.senior.application.position.interfaces.CreatePosition;
import com.senior.application.position.interfaces.PositionStore;
import com.senior.domain.position.Position;

public class CreatePositionService implements CreatePosition {
    private final PositionStore positions;

    public CreatePositionService(PositionStore positions) {
        this.positions = positions;
    }

    @Override
    public Position create(String title, String level) {
        return positions.save(new Position(null, title, level));
    }
}
