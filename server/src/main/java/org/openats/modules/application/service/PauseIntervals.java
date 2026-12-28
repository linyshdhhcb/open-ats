package org.openats.modules.application.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** Half-open intervals. Calendars are supplied as working windows, never inferred for historical records. */
final class PauseIntervals {
    private PauseIntervals() {}

    record Range(Instant start, Instant end) {}

    static Duration union(Range window, List<Range> pauses) {
        Instant cursor = window.start();
        var result = Duration.ZERO;
        for (var pause : pauses.stream().sorted(Comparator.comparing(Range::start)).toList()) {
            if (!cursor.isBefore(window.end())) break;
            Instant start = pause.start().isAfter(cursor) ? pause.start() : cursor;
            Instant end = pause.end() == null || pause.end().isAfter(window.end()) ? window.end() : pause.end();
            if (end.isAfter(start)) {
                result = result.plus(Duration.between(start, end));
                cursor = end;
            }
        }
        return result;
    }

    static Duration workingPaused(List<Range> workingWindows, List<Range> pauses) {
        return workingWindows.stream().map(window -> union(window, pauses)).reduce(Duration.ZERO, Duration::plus);
    }
}
