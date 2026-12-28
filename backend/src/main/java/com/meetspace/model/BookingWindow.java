package com.meetspace.model;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Pure time rules shared by availability checks and booking creation. */
public final class BookingWindow {
    private BookingWindow() {}

    public static Instant normalize(Instant instant) {
        return instant == null ? null : instant.truncatedTo(ChronoUnit.MILLIS);
    }

    public static boolean validDuration(Instant start, Instant end) {
        if (start == null || end == null || !end.isAfter(start)) return false;
        Duration duration = Duration.between(start, end);
        return duration.compareTo(Duration.ofMinutes(15)) >= 0 && duration.compareTo(Duration.ofHours(8)) <= 0;
    }

    public static boolean future(Instant start, Instant now) {
        return start != null && now != null && start.isAfter(now);
    }

    /** Half-open intervals: adjacent bookings do not overlap. */
    public static boolean overlaps(Instant firstStart, Instant firstEnd, Instant secondStart, Instant secondEnd) {
        return firstStart.isBefore(secondEnd) && secondStart.isBefore(firstEnd);
    }
}
