package com.senior.infrastructure.events.consumer;

import com.senior.domain.employee.EmployeeEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EmployeeEventListener {
    private final EmployeeHistoryRepository history;

    public EmployeeEventListener(EmployeeHistoryRepository history) {
        this.history = history;
    }

    @Transactional
    public void consume(EmployeeEvent event) {
        String id = event.eventId().toString();
        if (!history.existsById(id)) {
            history.saveAndFlush(new EmployeeHistory(event));
        }
    }
}
