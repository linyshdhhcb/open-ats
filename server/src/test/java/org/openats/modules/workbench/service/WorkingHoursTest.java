package org.openats.modules.workbench.service;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkingHoursTest {
    private static final long HOUR = 3_600_000;
    private static Instant at(String local) { return Instant.parse("2030-01-" + local + ":00+08:00"); }

    @Test
    void freezesRepeatExactlyAcrossEveningAndWeekend() {
        var paused = at("04T16:00"); // Friday
        var due = at("04T18:00");
        assertEquals(2*HOUR,WorkingHours.remaining(paused,due));
        var resumed = WorkingHours.resume(due,paused,at("05T15:00"),2*HOUR);
        assertEquals(at("07T11:00"),resumed);
        var again = at("07T09:30");
        long balance = WorkingHours.remaining(again,resumed);
        assertEquals(90*60_000,balance);
        assertEquals(at("08T10:00"),WorkingHours.resume(resumed,again,at("07T17:30"),balance));
        assertEquals(5*9*HOUR,WorkingHours.remaining(at("04T12:00"),at("11T12:00")));
        assertEquals(at("11T12:00"),WorkingHours.resume(at("11T12:00"),at("04T12:00"),at("04T12:00"),5*9*HOUR));
    }

    @Test
    void overdueAndWorkdayBoundaries() {
        var old = at("04T16:00");
        assertEquals(old,WorkingHours.resume(old,at("04T17:00"),at("07T11:30"),0));
        assertEquals(at("07T09:00"),WorkingHours.resume(at("07T09:00"),at("04T18:00"),at("06T12:00"),0));
        assertEquals(at("07T18:00"),WorkingHours.resume(at("04T18:00"),at("04T09:00"),at("06T12:00"),9*HOUR));
        assertTrue(WorkingHours.accepts(at("04T18:00")));
        assertTrue(WorkingHours.accepts(at("04T09:00")));
        assertFalse(WorkingHours.accepts(at("04T18:01")));
        assertFalse(WorkingHours.accepts(at("05T09:00")));
    }
}
