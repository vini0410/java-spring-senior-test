package com.senior.infrastructure.events.consumer;

import com.senior.domain.employee.EmployeeEvent;
import org.springframework.stereotype.Component;

@Component
public class EmployeeEventListener {
    private final EmployeeHistoryRepository history;

    public EmployeeEventListener(EmployeeHistoryRepository history) {
        this.history = history;
    }

    public void consume(EmployeeEvent event) {
        String id = event.eventId().toString();
        if (!history.existsById(id)) {
            history.saveAndFlush(new EmployeeHistory(event));
        }
    }
}
