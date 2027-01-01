package org.openats.modules.application.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.List;

public interface Booking {
    record Option(Long optionId, @JsonFormat(shape=JsonFormat.Shape.STRING) Instant startsAt,
                  @JsonFormat(shape=JsonFormat.Shape.STRING) Instant endsAt, String zoneId, String location,
                  boolean selected, int roundNo, long arrangementVersion) {}
    boolean cancelSelected(Long application, Long option, long version);
    List<Integer> cancelledRounds(Long application);
    List<Option> options(Long application);
    boolean choose(Long application, Long option, Long previous);
    boolean choose(Long application, Long option, Long previous, Long version);
}
