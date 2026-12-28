package org.openats.modules.application.mapper;

import java.util.List;
import java.time.Instant;
import java.math.BigDecimal;
import org.apache.ibatis.annotations.Mapper;
import org.openats.modules.application.dto.ReferralDTO.*;

@Mapper
public interface ReferralMapper {
    record Progress(Long id, String title, String name, String status, Instant createdAt) {}
    record Row(Long id, Long company, Long opening, Long department, Long publication, String title,
               Long employee, String employeeName, String name, String email, String status, Instant createdAt,
               Long application, Long verifier, String evidence, Instant confirmed, Instant untilAt, boolean protectedNow,
               int rule, int version, Long winner, boolean disputed, String reason, boolean arrived, boolean expired) {}
    record Entry(String action, BigDecimal amount, String currency, String receipt, Instant createdAt) {}
    Row first(Long application);
    List<Progress> mine(Long actor);
    Long submit(Long actor, Lead input);
    List<Row> rows(Long id);
    Long lock(Long id);
    int verify(Verify input, Long actor, Long application, String status, Instant origin);
    boolean sameOpening(Long application, Long opening);
    boolean conflicts(Long opening, String email);
    boolean ended(Long application);
    boolean participant(Long application, Long actor);
    int decide(Long application, int version, Long winner, boolean disputed, String reason, Long actor);
    List<Entry> entries(Long application);
    int record(Reward input, Long application, Long actor);
}
