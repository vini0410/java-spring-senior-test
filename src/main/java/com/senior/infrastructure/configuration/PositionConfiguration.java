package com.senior.infrastructure.configuration;

import com.senior.application.position.impl.CreatePositionService;
import com.senior.application.position.interfaces.CreatePosition;
import com.senior.application.position.interfaces.PositionStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PositionConfiguration {
    @Bean
    CreatePosition createPosition(PositionStore positions) {
        return new CreatePositionService(positions);
    }
}
