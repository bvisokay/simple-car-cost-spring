package com.simplecarcost.insights;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class InsightsController {
    private static final int MAX_ENTRIES = 100;

    /// `enabled` is false when the activity log is switched off, so the page can say so.
    record ActivityView(boolean enabled, List<ActivityRepository.Count> counts, List<ActivityRepository.Entry> recent) {}

    private final ActivityRepository activity;
    private final boolean enabled;

    InsightsController(ActivityRepository activity, @Value("${app.activity-enabled}") boolean enabled) {
        this.activity = activity;
        this.enabled = enabled;
    }

    @GetMapping("/api/v1/insights/activity")
    ActivityView activity(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "25") int limit) {
        var userId = UUID.fromString(jwt.getSubject());
        return new ActivityView(enabled, activity.counts(userId), activity.recent(userId, Math.clamp(limit, 1, MAX_ENTRIES)));
    }
}
