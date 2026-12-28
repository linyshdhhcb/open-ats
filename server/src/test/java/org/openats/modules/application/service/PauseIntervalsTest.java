package org.openats.modules.application.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openats.modules.application.api.PauseWork;
import org.openats.modules.application.service.PauseIntervals.Range;

import static org.junit.jupiter.api.Assertions.*;

class PauseIntervalsTest {
    private static Instant hour(int h) {
        return Instant.EPOCH.plus(Duration.ofHours(h));
    }

    @Test
    void overlappingPausesFreezeOnlyWorkingHours() {
        var visit = new Range(hour(9), hour(17));
        var windows = List.of(new Range(hour(9), hour(12)), new Range(hour(13), hour(17)));
        var stops = List.of(new Range(hour(11), hour(15)), new Range(hour(10), hour(14)));
        var stopped = PauseIntervals.union(visit, stops);
        var frozen = PauseIntervals.workingPaused(windows, stops);
        assertEquals(Duration.ofHours(5), stopped);
        assertEquals(Duration.ofHours(4), frozen);
        assertEquals(Duration.ofHours(3), Duration.ofHours(8).minus(stopped));
        assertEquals(Duration.ofHours(3), Duration.ofHours(7).minus(frozen));
        var remaining = Duration.between(hour(10), hour(11));
        assertEquals(hour(16), hour(15).plus(remaining));
        assertEquals(Duration.ofHours(8), PauseIntervals.union(visit, List.of(new Range(hour(7), null))));
    }

    @Test
    void missingOrDuplicateSourceCannotMeanNoDuties() {
        PauseWork source = new PauseWork() {
            public String type() { return "INTERVIEW"; }
            public List<Disposition> inspect(Long c, Long v, Long version, Long assignment) { return List.of(); }
        };
        assertFalse(PauseService.complete(List.of()));
        assertFalse(PauseService.complete(List.of(source, source)));
    }
}
