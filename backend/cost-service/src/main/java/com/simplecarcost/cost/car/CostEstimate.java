package com.simplecarcost.cost.car;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.simplecarcost.cost.user.Settings;

/// Useful months left in a car and what each one costs. Both are null once a car has reached its useful life.
record CostEstimate(Integer remainingMonths, BigDecimal costPerRemainingMonth) {

    static CostEstimate of(int price, int miles, Settings settings) {
        long milesLeft = settings.usefulMiles() - miles;
        if (milesLeft <= 0) {
            return new CostEstimate(null, null);
        }
        // months = milesLeft / (annualMiles / 12). Only the displayed month count is rounded, not the one used for cost.
        var months = Math.round(milesLeft * 12.0 / settings.annualMiles());
        var cost = BigDecimal.valueOf((long) price * settings.annualMiles())
                .divide(BigDecimal.valueOf(milesLeft * 12), 2, RoundingMode.HALF_UP);
        return new CostEstimate((int) months, cost);
    }
}
