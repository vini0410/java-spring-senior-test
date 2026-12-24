package com.senior.infrastructure.events.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.senior.application.employee.interfaces.EmployeeEventPublisher;
import com.senior.domain.employee.EmployeeEvent;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaEmployeeEventPublisher implements EmployeeEventPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    private final String topic;

    public KafkaEmployeeEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper json,
                                       @Value("${app.kafka.employee-topic}") String topic) {
        this.kafka = kafka;
        this.json = json;
        this.topic = topic;
    }

    @Override
    public void publish(EmployeeEvent event) {
        try {
            String payload = json.writeValueAsString(EmployeeEventMessage.from(event));
            kafka.send(topic, event.employeeId().toString(), payload).get(20, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Employee event publication interrupted");
        } catch (JsonProcessingException | ExecutionException | TimeoutException failure) {
            throw new IllegalStateException("Employee event publication failed");
        }
    }
}
