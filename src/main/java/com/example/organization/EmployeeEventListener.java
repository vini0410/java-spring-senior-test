package com.example.organization;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class EmployeeEventListener {
    private static final Logger log = LoggerFactory.getLogger(EmployeeEventListener.class);

    @Async
    @TransactionalEventListener
    public void onEmployeeCreated(EmployeeCreatedEvent event) {
        log.info("Employee created: id={}", event.id());
    }
}
