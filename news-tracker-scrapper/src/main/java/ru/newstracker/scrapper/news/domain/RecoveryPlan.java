package ru.newstracker.scrapper.news.domain;

import java.time.*;

public record RecoveryPlan(Instant from, Instant through, boolean gap) {
    private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");

    public static RecoveryPlan plan(Instant last, Instant oldest, Instant now, boolean archive) {
        if (last == null || !last.isBefore(now)) return new RecoveryPlan(null, now, false);
        boolean missed = oldest != null && oldest.isAfter(last);
        boolean downtime = last.plusSeconds(600).isBefore(now);
        if (!archive || !(missed || downtime)) return new RecoveryPlan(null, now, missed);
        var end = last.atZone(MOSCOW).toLocalDate().plusDays(3).atStartOfDay(MOSCOW).toInstant();
        return new RecoveryPlan(last.minusSeconds(120), end.isBefore(now) ? end : now, false);
    }
}
