package com.simplecarcost.cost.car;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import com.simplecarcost.cost.user.Settings;
import org.junit.jupiter.api.Test;

class CostEstimateTest {
    @Test
    void dividesPriceByMonthsLeft() {
        // (150,000 - 50,000) / 1,250 = 80 months
        assertThat(CostEstimate.of(20_000, 50_000, Settings.DEFAULT))
                .isEqualTo(new CostEstimate(80, new BigDecimal("250.00")));
    }

    @Test
    void costUsesUnroundedMonths() {
        // 99,000 / 1,250 = 79.2 months, shown as 79; 10,000 / 79.2 = 126.26 (dividing by 79 would give 126.58)
        assertThat(CostEstimate.of(10_000, 51_000, Settings.DEFAULT))
                .isEqualTo(new CostEstimate(79, new BigDecimal("126.26")));
    }

    @Test
    void usesTheOwnersSettings() {
        assertThat(CostEstimate.of(12_000, 100_000, new Settings(12_000, 220_000)))
                .isEqualTo(new CostEstimate(120, new BigDecimal("100.00")));
    }

    @Test
    void hasNoEstimateAtOrPastUsefulLife() {
        assertThat(CostEstimate.of(5_000, 150_000, Settings.DEFAULT)).isEqualTo(new CostEstimate(null, null));
        assertThat(CostEstimate.of(5_000, 200_000, Settings.DEFAULT)).isEqualTo(new CostEstimate(null, null));
    }

    @Test
    void largestValuesDoNotOverflow() {
        assertThat(CostEstimate.of(250_000, 499_999, new Settings(200_000, 500_000)).costPerRemainingMonth())
                .isEqualByComparingTo("4166666666.67");
    }
}
