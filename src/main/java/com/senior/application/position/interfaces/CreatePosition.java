package com.senior.application.position.interfaces;

import com.senior.domain.position.Position;

public interface CreatePosition {
    Position create(String title, String level);
}
