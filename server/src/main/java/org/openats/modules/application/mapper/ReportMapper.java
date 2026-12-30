package org.openats.modules.application.mapper;

import java.time.*;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.openats.modules.application.dto.ReportDTO;

@Mapper
public interface ReportMapper {
    record Option(Long id, String name) {}
    record Fact(Long id, Long candidate, Long opening, LocalDate applied, String stage, LocalDate terminal,
                String referral, LocalDate accepted, String precision, String source) {}
    record Visit(Long application, String metric, long seconds, long net, boolean ongoing) {}
    record Fill(Long application, Long opening, Long seat, LocalDate opened, LocalDate accepted,
                LocalDate arrived, Instant verified, Instant released) {}
    record Work(Long opening, Long employee, String name, long handled, long pending) {}
    record Snapshot(Long id, Instant cutoff, int rule, String result) {}
    List<Option> departments(List<Long> ids);
    List<Option> companies(List<Long> ids);
    Instant cutoff();
    List<Fact> facts(ReportDTO q, Instant asOf, boolean detail);
    List<Visit> visits(ReportDTO q, Instant asOf, boolean detail);
    List<Fill> fills(ReportDTO q, Instant asOf, boolean detail);
    List<Work> work(ReportDTO q, Instant asOf);
    List<Snapshot> history(ReportDTO q, Long actor, String scope);
    int publish(ReportDTO q, Long actor, String scope, Instant cutoff, String result);
}
