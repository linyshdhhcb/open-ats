package org.openats.modules.workbench.service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Calendar 1. Shanghai time, Monday through Friday, 09:00–18:00. Never used for appointments. */
final class WorkingHours {
    static final int VERSION = 1;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalTime OPEN = LocalTime.of(9,0);
    private static final LocalTime CLOSE = LocalTime.of(18,0);
    private static final long DAY_MS = Duration.between(OPEN,CLOSE).toMillis();

    private WorkingHours() {}

    static boolean accepts(Instant due) {
        if (due.compareTo(Instant.parse("9999-12-31T10:00:00Z")) > 0) return false;
        var local = due.atZone(ZONE);
        return local.getDayOfWeek().getValue() <= 5 && !local.toLocalTime().isBefore(OPEN)
                && !local.toLocalTime().isAfter(CLOSE) && local.getNano()%1_000_000==0;
    }

    private static LocalDate monday(LocalDate date) {
        return date.minusDays(date.getDayOfWeek().getValue()-1);
    }

    private static long elapsedThisWeek(Instant stamp) {
        var local = stamp.atZone(ZONE);
        int days = local.getDayOfWeek().getValue()-1;
        if (days>=5) return 5*DAY_MS;
        long today = Duration.between(OPEN,local.toLocalTime()).toMillis();
        return days*DAY_MS + Math.max(0,Math.min(today,DAY_MS));
    }

    static long remaining(Instant from, Instant due) {
        if (!due.isAfter(from)) return 0;
        long weeks = ChronoUnit.WEEKS.between(monday(from.atZone(ZONE).toLocalDate()),
                monday(due.atZone(ZONE).toLocalDate()));
        return weeks*5*DAY_MS + elapsedThisWeek(due) - elapsedThisWeek(from);
    }

    static Instant resume(Instant due, Instant paused, Instant resumed, long remainingMillis) {
        if (!due.isAfter(paused)) return due; // Already overdue before suspension.
        if (due.isAfter(resumed) && remaining(paused,resumed)==0) return due;
        long total = elapsedThisWeek(resumed) + remainingMillis;
        // A positive interval ending exactly at close belongs to that workday.
        long days = (remainingMillis>0 ? total-1 : total)/DAY_MS;
        LocalDate day = monday(resumed.atZone(ZONE).toLocalDate()).plusWeeks(days/5).plusDays(days%5);
        return day.atTime(OPEN).atZone(ZONE).toInstant().plusMillis(total-days*DAY_MS);
    }
}
