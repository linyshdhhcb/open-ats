package org.openats.modules.application.api;

import java.time.Instant;
import java.util.List;

public interface Booking {
    record Option(Long optionId, Instant startsAt, Instant endsAt, String zoneId, String location, boolean selected) {}
    List<Option> options(Long application);
    boolean choose(Long application, Long option, Long previous);
}
