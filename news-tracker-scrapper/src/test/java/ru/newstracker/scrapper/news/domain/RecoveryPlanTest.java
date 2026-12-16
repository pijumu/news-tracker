package ru.newstracker.scrapper.news.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class RecoveryPlanTest {
    private final Instant last = Instant.parse("2026-03-01T04:30:00Z");

    @Test
    void resumesInMoscowCalendarChunksWithOverlap() {
        var plan = RecoveryPlan.plan(last, last.plusSeconds(5), last.plusSeconds(800000), true);
        assertEquals(last.minusSeconds(120), plan.from());
        assertEquals(Instant.parse("2026-03-03T21:00:00Z"), plan.through());
    }

    @Test
    void flagsExpiredFeedAndDoesNotInventGapOnFirstRun() {
        var now = last.plusSeconds(3600);
        assertTrue(RecoveryPlan.plan(last, now, now, false).gap());
        assertFalse(RecoveryPlan.plan(null, now, now, false).gap());
        assertNull(
                RecoveryPlan.plan(last, last.minusSeconds(10), last.plusSeconds(120), true).from());
    }
}
