package org.openats.modules.workbench.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorkItem(String itemKey, Long companyId, String kind, String status, Long ownerId, String ownerName,
                       Long openingId, String openingTitle, Long applicationId, String candidateName,
                       Long visitId, Integer flowVersion, String stage,
                       @JsonFormat(shape=JsonFormat.Shape.STRING) Instant scheduledAt,
                       @JsonFormat(shape=JsonFormat.Shape.STRING) Instant dueAt,
                       Long interviewId, Long participationId, Integer roundNo, Long offerId,
                       Long taskId, boolean canAct, @JsonFormat(shape=JsonFormat.Shape.STRING) Instant openedAt,
                       boolean canScreen, boolean canRemind, boolean canSetDeadline, Long remainingMinutes) {
    public Instant calendarTime() {
        return scheduledAt != null ? scheduledAt : dueAt;
    }

    public boolean internalDeadline() {
        return "SCREENING".equals(kind) || "SUPPLEMENT".equals(kind) || "REVIEW".equals(kind);
    }

    public WorkItem forDisplay(boolean team, boolean manage) {
        if (!team && taskId == null) return this;
        boolean remind = team && manage && canAct && !"PRIVACY".equals(kind);
        // Anonymous assessments deliberately expose only the original task reference.
        return new WorkItem(itemKey,companyId,kind,status,ownerId,ownerName,
                team ? openingId : null, team ? openingTitle : null, null,null,null,null,null,
                scheduledAt,dueAt,null,null,roundNo,null,team ? null : taskId,!team && canAct,openedAt,false,
                remind,remind && internalDeadline(),remainingMinutes);
    }
}
