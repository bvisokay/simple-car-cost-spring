package com.simplecarcost.cost.car;

import java.util.Locale;

import com.simplecarcost.cost.Limits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/// What a user submits, whether adding, editing, importing or test driving. All of them share these rules.
record CarInput(
        @NotNull @Size(min = Limits.DESCRIPTION_MIN, max = Limits.DESCRIPTION_MAX) String description,
        @NotNull @Min(Limits.PRICE_MIN) @Max(Limits.PRICE_MAX) Integer price,
        @NotNull @Min(Limits.MILES_MIN) @Max(Limits.MILES_MAX) Integer miles,
        @Size(max = Limits.LINK_MAX)
        @Pattern(regexp = "(?i)https?://[\\p{L}\\p{N}.-]+(:\\d{1,5})?([/?#]\\S*)?", message = "must be a web address") String link) {

    CarInput {
        description = description == null ? null : description.strip();
        link = normalizeLink(link);
    }

    /// Blank means no link. A bare domain gets https://. Anything else is left for the pattern to judge,
    /// so `javascript:` and similar links are rejected.
    private static String normalizeLink(String link) {
        if (link == null || link.isBlank()) {
            return null;
        }
        var stripped = link.strip();
        var lower = stripped.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://") ? stripped : "https://" + stripped;
    }
}
