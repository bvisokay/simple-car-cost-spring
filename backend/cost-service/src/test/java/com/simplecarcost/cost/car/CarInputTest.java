package com.simplecarcost.cost.car;

import static org.assertj.core.api.Assertions.assertThat;

import com.simplecarcost.cost.Limits;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CarInputTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private boolean valid(CarInput input) {
        return validator.validate(input).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "http://example.com/a, http://example.com/a",
            "https://example.com, https://example.com",
            "example.com/car?id=1, https://example.com/car?id=1",
            "'  example.com  ', https://example.com"})
    void normalizesLinks(String given, String expected) {
        var input = new CarInput("Jeep", 1, 0, given);
        assertThat(input.link()).isEqualTo(expected);
        assertThat(valid(input)).isTrue();
    }

    @Test
    void blankLinkMeansNoLink() {
        assertThat(new CarInput("Jeep", 1, 0, "  ").link()).isNull();
        assertThat(valid(new CarInput("Jeep", 1, 0, null))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "ftp://example.com", "data:text/html,x", "two words"})
    void rejectsOtherLinks(String link) {
        assertThat(valid(new CarInput("Jeep", 1, 0, link))).isFalse();
    }

    @Test
    void enforcesLimits() {
        assertThat(valid(new CarInput("x".repeat(Limits.DESCRIPTION_MAX), Limits.PRICE_MAX, Limits.MILES_MAX, null))).isTrue();
        assertThat(valid(new CarInput(" ab ", 1, 0, null))).isFalse();
        assertThat(valid(new CarInput("x".repeat(Limits.DESCRIPTION_MAX + 1), 1, 0, null))).isFalse();
        assertThat(valid(new CarInput("Jeep", 0, 0, null))).isFalse();
        assertThat(valid(new CarInput("Jeep", Limits.PRICE_MAX + 1, 0, null))).isFalse();
        assertThat(valid(new CarInput("Jeep", 1, -1, null))).isFalse();
        assertThat(valid(new CarInput("Jeep", 1, Limits.MILES_MAX + 1, null))).isFalse();
        assertThat(valid(new CarInput("Jeep", null, null, null))).isFalse();
    }
}
