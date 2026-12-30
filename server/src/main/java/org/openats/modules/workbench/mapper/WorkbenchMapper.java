package org.openats.modules.workbench.mapper;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.openats.modules.workbench.vo.WorkItem;

@Mapper
public interface WorkbenchMapper {
    record Fact(String source, Long objectId, Long assignmentId, Long ownerId, String ownerName,
                Long departmentId, Long openingId, String title, boolean confidential,
                Long applicationId, String candidateName, Long visitId, Integer flowVersion, String stage,
                Long interviewId, Long participationId, Integer roundNo, Long offerId, Long taskId,
                Instant openedAt, Instant scheduledAt, Instant dueAt, boolean done, boolean paused) {}

    List<Long> companies(@Param("actor") Long actor, @Param("company") Long company);

    Long lockCompany(@Param("company") Long company);

    Long lockApplication(@Param("company") Long company, @Param("application") Long application);

    int setDeadline(@Param("item") WorkItem item, @Param("due") Instant due,
                    @Param("version") int version, @Param("actor") Long actor);

    record Clock(String itemKey, Instant dueAt, int calendarVersion, long version, Long remainingMs,
                 Instant startedAt, Instant endedAt) {}

    List<Clock> clocks(@Param("company") Long company, @Param("visit") Long visit, @Param("pause") Long pause);

    int adjustClock(@Param("company") Long company, @Param("key") String key, @Param("version") long version,
                    @Param("due") Instant due, @Param("paused") Instant paused, @Param("remaining") Long remaining);

    List<Fact> facts(@Param("actor") Long actor, @Param("company") Long company,
                     @Param("team") boolean team, @Param("managers") List<Grant> managers);
}
