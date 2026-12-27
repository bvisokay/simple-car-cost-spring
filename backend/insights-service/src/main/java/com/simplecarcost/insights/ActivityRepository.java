package com.simplecarcost.insights;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ActivityRepository {
    /// The message format. cost-service owns it; unknown extra fields are ignored.
    record Event(UUID id, UUID userId, String type, String detail, Instant occurredAt) {}

    record Entry(UUID id, String type, String detail, OffsetDateTime occurredAt) {}

    record Count(String type, long count) {}

    private final JdbcClient db;

    ActivityRepository(JdbcClient db) {
        this.db = db;
    }

    /// Returns false when the event was already stored.
    boolean save(Event event) {
        return db.sql("INSERT INTO activity (id, user_id, type, detail, occurred_at) VALUES (?, ?, ?, ?, ?) ON CONFLICT (id) DO NOTHING")
                .param(event.id()).param(event.userId()).param(event.type()).param(event.detail())
                .param(event.occurredAt().atOffset(ZoneOffset.UTC))
                .update() == 1;
    }

    List<Entry> recent(UUID userId, int limit) {
        return db.sql("SELECT id, type, detail, occurred_at FROM activity WHERE user_id = ? ORDER BY occurred_at DESC, id LIMIT ?")
                .param(userId).param(limit).query(Entry.class).list();
    }

    List<Count> counts(UUID userId) {
        return db.sql("SELECT type, count(*) AS count FROM activity WHERE user_id = ? GROUP BY type ORDER BY type")
                .param(userId).query(Count.class).list();
    }
}
