package com.simplecarcost.cost.activity;

import java.time.Instant;
import java.util.UUID;

import com.simplecarcost.cost.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/// Sends activity to Kafka on a best-effort basis. If Kafka is down or turned off, the request still
/// succeeds and the log entry is lost. Do not build anything on this that must not lose data.
@Component
public class ActivityLog {
    public static final String TOPIC = "activity.v1";
    private static final Logger log = LoggerFactory.getLogger(ActivityLog.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;
    private final boolean enabled;

    ActivityLog(KafkaTemplate<String, String> kafka, JsonMapper json, AppProperties properties) {
        this.kafka = kafka;
        this.json = json;
        this.enabled = properties.activityEnabled();
    }

    public void record(UUID userId, ActivityEvent.Type type, String detail) {
        if (!enabled) {
            return;
        }
        var event = new ActivityEvent(UUID.randomUUID(), userId, type, detail, Instant.now());
        // send() can block while it looks for the broker, so keep it off the request thread.
        Thread.ofVirtual().name("activity").start(() -> {
            try {
                kafka.send(TOPIC, userId.toString(), json.writeValueAsString(event)).get();
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            } catch (Exception ex) {
                log.warn("Activity {} was not logged: {}", type, ex.getMessage());
            }
        });
    }
}
