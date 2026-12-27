package com.simplecarcost.cost.activity;

import java.time.Instant;
import java.util.UUID;

/// One line in a user's activity log. The JSON form is the contract with insights-service (see README).
public record ActivityEvent(UUID id, UUID userId, Type type, String detail, Instant occurredAt) {
    public enum Type { REGISTERED, SIGNED_IN, PASSWORD_CHANGED, SETTINGS_UPDATED, CAR_ADDED, CAR_UPDATED, CAR_REMOVED }
}
