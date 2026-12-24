package com.senior.infrastructure.events.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.senior.domain.employee.EmployeeEvent;
import com.senior.infrastructure.events.consumer.EmployeeEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaEmployeeEventConsumer {
    private static final Logger LOG = LoggerFactory.getLogger(KafkaEmployeeEventConsumer.class);
    private final ObjectMapper json;
    private final EmployeeEventListener history;

    public KafkaEmployeeEventConsumer(ObjectMapper json, EmployeeEventListener history) {
        this.json = json;
        this.history = history;
    }

    @KafkaListener(topics = "${app.kafka.employee-topic}")
    public void receive(String payload) {
        EmployeeEventMessage message;
        try {
            message = json.readValue(payload, EmployeeEventMessage.class);
        } catch (JsonProcessingException failure) {
            throw new IllegalArgumentException("Invalid employee event");
        }
        if (message == null) throw new IllegalArgumentException("Invalid employee event");
        EmployeeEvent event = message.toEvent();
        history.consume(event);
        LOG.info("Employee event consumed: eventId={}", event.eventId());
    }
}
