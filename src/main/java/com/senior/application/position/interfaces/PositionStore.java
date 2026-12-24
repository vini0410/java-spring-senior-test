package com.senior.application.position.interfaces;

import com.senior.domain.position.Position;

public interface PositionStore {
    Position save(Position position);
}
