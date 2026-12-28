package org.openats.modules.application.mapper;

import java.util.List;
import java.time.Instant;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ScreenMapper {
    record Context(Long companyId, Long departmentId, Long applicationId, Long visitId, Long resumeId,
                   Long ownerId, boolean confidential) {}
    record Round(Long roundId, Long resumeId, int roundNo, String approvedSummary, String decision,
                 String basis, Long reviewedBy) {}
    record Task(Long taskId, Long roundId, Long employeeId, Long assignmentId, Long version,
                Integer score, String commentText, Instant submittedAt, Instant replacedAt) {}
    Context context(Long application);
    List<Round> rounds(Long visit);
    List<Task> tasks(Long round);
    Long assigned(Long task, Long actor);
    List<Long> mine(Long actor);
    Long create(Context ctx, int number, String summary, Long actor);
    int assign(Long round, Long employee, Long assignment, Long actor);
    int replace(Long task);
    int rate(Long task, Long version, Integer score, String comment, boolean submit);
    int review(Long round, String decision, String basis, Long actor);
    boolean blocked(Long visit, Long application);
}
