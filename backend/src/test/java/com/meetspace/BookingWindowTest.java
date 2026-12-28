package com.meetspace;

import com.meetspace.model.BookingWindow;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class BookingWindowTest {
    private final Instant start = Instant.parse("2027-06-01T10:00:00Z");

    @Test
    void durationRules() {
        assertFalse(BookingWindow.validDuration(start, start.plusSeconds(899)));
        assertTrue(BookingWindow.validDuration(start, start.plusSeconds(900)));
        assertTrue(BookingWindow.validDuration(start, start.plus(Duration.ofHours(8))));
        assertFalse(BookingWindow.validDuration(start, start.plus(Duration.ofHours(8)).plusSeconds(1)));
        assertFalse(BookingWindow.validDuration(start, start));
        assertFalse(BookingWindow.future(start, start));
        assertTrue(BookingWindow.future(start.plusSeconds(1), start));
    }

    @Test
    void overlapUsesHalfOpenIntervals() {
        Instant end = start.plus(Duration.ofHours(1));
        assertTrue(BookingWindow.overlaps(start, end, start.plusSeconds(60), end.plusSeconds(60)));
        assertTrue(BookingWindow.overlaps(start, end, start, end));
        assertFalse(BookingWindow.overlaps(start, end, end, end.plusSeconds(900)));
        assertFalse(BookingWindow.overlaps(start, end, start.minusSeconds(900), start));
    }

    @Test
    void millisecondsAreCanonical() {
        assertEquals(Instant.parse("2027-06-01T10:00:00.123Z"),
                BookingWindow.normalize(Instant.parse("2027-06-01T10:00:00.123456789Z")));
    }
}
