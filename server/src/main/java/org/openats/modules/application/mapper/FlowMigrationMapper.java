package org.openats.modules.application.mapper;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.application.vo.FlowMigrationVO.Receipt;
import org.openats.modules.application.vo.FlowMigrationVO.Row;
import org.openats.modules.opening.api.ApplicationAccess.Scope;

@Mapper
public interface FlowMigrationMapper {
    record Fact(Long applicationId, Long version, Integer flowVersion, String stage, Long visitId,
                Long itemId, Long migratedVisit, Long migratedVersion, Integer previousFlow, String previousStage,
                String migratedDigest, String stateDigest, String blocker, Long openingVersion,
                Instant workStartedAt, int deadlineCount) {}
    record Key(Long company, Long actor, Long assignment, Long opening, String operation,
               String requestId, String previewDigest, String requestDigest, String reason) {}
    record Prior(Long assignmentId, Long openingId, String requestDigest, String batchId) {}

    List<Long> lockApplications(@Param("scope") Scope scope, @Param("opening") Long opening,
                                @Param("ids") List<Long> ids);
    List<Long> lockVisits(@Param("scope") Scope scope, @Param("ids") List<Long> ids);
    List<Fact> facts(@Param("scope") Scope scope, @Param("opening") Long opening, @Param("ids") List<Long> ids,
                     @Param("after") long after, @Param("revert") boolean revert);
    Prior prior(Key key);
    List<Receipt> receipts(@Param("company") Long company, @Param("batch") String batch);
    Instant timestamp();
    int leave(@Param("k") Key key, @Param("r") Row row, @Param("at") Instant at);
    int change(@Param("k") Key key, @Param("r") Row row);
    Long enter(@Param("k") Key key, @Param("r") Row row, @Param("at") Instant at);
    int deadlines(@Param("k") Key key, @Param("r") Row row, @Param("visit") Long visit);
    int remember(@Param("k") Key key, @Param("r") Row row, @Param("visit") Long visit,
                 @Param("batch") String batch, @Param("at") Instant at, @Param("fact") Fact fact);
}
