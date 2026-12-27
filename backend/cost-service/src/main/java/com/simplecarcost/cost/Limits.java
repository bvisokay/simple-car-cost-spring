package com.simplecarcost.cost;

/// Every validation limit in the app. Change a limit here and nowhere else:
/// request validation uses these constants, and the frontend reads them from `GET /api/v1/limits`.
public final class Limits {
    public static final int USERNAME_MIN = 3;
    public static final int USERNAME_MAX = 30;
    public static final int EMAIL_MAX = 254;
    public static final int PASSWORD_MIN = 8;
    public static final int PASSWORD_MAX = 50;

    public static final int DESCRIPTION_MIN = 3;
    public static final int DESCRIPTION_MAX = 60;
    public static final int PRICE_MIN = 1;
    public static final int PRICE_MAX = 250_000;
    public static final int MILES_MIN = 0;
    public static final int MILES_MAX = 350_000;
    public static final int LINK_MAX = 299;

    public static final int ANNUAL_MILES_MIN = 1_200;
    public static final int ANNUAL_MILES_MAX = 200_000;
    public static final int ANNUAL_MILES_DEFAULT = 15_000;
    public static final int USEFUL_MILES_MIN = 12_000;
    public static final int USEFUL_MILES_MAX = 500_000;
    public static final int USEFUL_MILES_DEFAULT = 150_000;

    private Limits() {}

    public record Range(int min, int max) {}

    /// JSON view of the limits. Text fields are measured in characters.
    public record View(Range username, Range password, Range description, Range price, Range miles, Range link,
                       Range annualMiles, Range usefulMiles) {
        public static final View CURRENT = new View(
                new Range(USERNAME_MIN, USERNAME_MAX),
                new Range(PASSWORD_MIN, PASSWORD_MAX),
                new Range(DESCRIPTION_MIN, DESCRIPTION_MAX),
                new Range(PRICE_MIN, PRICE_MAX),
                new Range(MILES_MIN, MILES_MAX),
                new Range(0, LINK_MAX),
                new Range(ANNUAL_MILES_MIN, ANNUAL_MILES_MAX),
                new Range(USEFUL_MILES_MIN, USEFUL_MILES_MAX));
    }
}
