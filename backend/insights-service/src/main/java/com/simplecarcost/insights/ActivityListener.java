package com.simplecarcost.insights;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
class ActivityListener {
    private static final Logger log = LoggerFactory.getLogger(ActivityListener.class);

    private final ActivityRepository activity;
    private final JsonMapper json;

    ActivityListener(ActivityRepository activity, JsonMapper json) {
        this.activity = activity;
        this.json = json;
    }

    @KafkaListener(topics = "activity.v1", autoStartup = "${app.activity-enabled}")
    void receive(String message) {
        ActivityRepository.Event event;
        try {
            event = json.readValue(message, ActivityRepository.Event.class);
        } catch (JacksonException ex) {
            log.warn("Skipped an unreadable activity message: {}", ex.getOriginalMessage());
            return;
        }
        if (event == null || event.id() == null || event.userId() == null || event.type() == null || event.occurredAt() == null) {
            log.warn("Skipped an incomplete activity message");
            return;
        }
        // A database error is thrown on purpose: Spring Kafka retries the message.
        activity.save(event);
    }
}
