package com.simplecarcost.cost.user;

import com.simplecarcost.cost.Limits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/// The assumptions behind every cost estimate.
public record Settings(
        @NotNull @Min(Limits.ANNUAL_MILES_MIN) @Max(Limits.ANNUAL_MILES_MAX) Integer annualMiles,
        @NotNull @Min(Limits.USEFUL_MILES_MIN) @Max(Limits.USEFUL_MILES_MAX) Integer usefulMiles) {

    public static final Settings DEFAULT = new Settings(Limits.ANNUAL_MILES_DEFAULT, Limits.USEFUL_MILES_DEFAULT);
}
