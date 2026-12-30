package org.openats.modules.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.model.CurrentStaff;
import org.openats.modules.application.api.PauseClock;
import org.openats.modules.application.api.PauseWork;
import org.openats.modules.application.api.PauseWork.Disposition;
import org.openats.modules.application.dto.PauseDTO;
import org.openats.modules.application.dto.ResumeDTO;
import org.openats.modules.application.dto.StageVisitDTO;
import org.openats.modules.application.entity.ApplicationEntity;
import org.openats.modules.application.entity.RegistrationEntity;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.vo.ActionPreviewVO;
import org.openats.modules.opening.api.ApplicationAccess.Operation;
import org.openats.modules.opening.api.ApplicationAccess.Scope;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class PauseService {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final CurrentStaff identity;
    private final ApplicationMapper mapper;
    private final List<PauseWork> sources;
    private final PauseClock clock;

    String json(List<Disposition> items) {
        try {
            return JSON.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("暂停事项序列化失败", e);
        }
    }

    static boolean complete(List<PauseWork> sources) {
        return sources.stream().map(PauseWork::type).collect(java.util.stream.Collectors.toSet())
                .containsAll(List.of("INTERVIEW", "DRAFT"));
    }

    static boolean needsReassignment(Scope scope, ApplicationEntity row) {
        return !scope.restricted() && row.getPauseId() != null && (!scope.assignmentId().equals(row.getHandlerAssignmentId())
                || !scope.actions().contains("APPLICATION_RESUME"));
    }

    ActionPreviewVO preview(Scope scope, ApplicationEntity row, Operation action, BoardDefinition flow) {
        boolean start = action == Operation.PAUSE;
        var blockers = new ArrayList<String>();
        if (!flow.ordinary(row.getStage())) blockers.add("仅普通在途阶段可以暂停或恢复，既有承诺不变");
        if (start && row.getPauseId() != null) blockers.add("当前应聘已暂停");
        if (!start && row.getPauseId() == null) blockers.add("当前应聘未暂停");
        if (!scope.actions().contains("APPLICATION_RESUME") || needsReassignment(scope, row))
            blockers.add("跟进人需要当前职位的恢复权限，请先改派");
        var items = new ArrayList<Disposition>();
        if (blockers.isEmpty()) {
            if (!complete(sources)) blockers.add("暂停事项来源不完整，请稍后重试");
            for (var source : sources) items.addAll(source.inspect(scope.companyId(), row.getVisitId(), row.getVersion(), scope.assignmentId()));
            items.sort(Comparator.comparing(Disposition::type).thenComparing(Disposition::id));
            for (var item : items) {
                boolean readable = switch (item.type()) {
                    case "INTERVIEW" -> scope.schedule() && identity.has("interview:query") && item.handlerAssignmentId() != null;
                    case "DRAFT" -> scope.actions().contains("OFFER_READ") && identity.has("offer:query");
                    default -> false;
                };
                if (!readable) {
                    blockers.add("存在未获授权或分工失效的待办，请先核对原场跟进人");
                    break;
                }
            }
        }
        return new ActionPreviewVO(blockers.isEmpty(), blockers,
                start ? List.of("复核到期不自动解除暂停，恢复后须重新拟稿") : List.of("恢复保留原访问，暂停前的草稿不会恢复"),
                List.of(), start ? flow.pauseReasons() : List.of(), false, scope.assignmentId(), row.getPauseId(),
                row.getResumeCondition(), row.getReviewDate(), blockers.isEmpty() ? items : List.of());
    }

    String apply(ApplicationEntity row, RegistrationEntity key, StageVisitDTO input, ActionPreviewVO preview) {
        key.setStage(row.getStage());
        key.setSourceStage(row.getStage());
        key.setResultVisitId(row.getVisitId());
        if (input instanceof PauseDTO pause) {
            if (!pause.getHandlerAssignmentId().equals(key.getAssignmentId())) return "请核对获派跟进人";
            if (pause.getReviewDate().isBefore(LocalDate.now(ZoneId.of("Asia/Shanghai")))
                    || pause.getReviewDate().getYear() > 9999) return "复核日不能早于今天";
            var option = preview.reasons().stream().filter(r -> r.code().equals(pause.getReasonCode())).findFirst().orElse(null);
            if (option == null || option.needsNote() && (pause.getReasonNote() == null || pause.getReasonNote().isBlank()))
                return "请核对暂停原因及所需说明";
            if (!preview.dispositions().equals(pause.getDispositions())) return "待办已变化，请重新预览";
            key.setReasonCode(pause.getReasonCode());
            key.setPauseId(mapper.pause(key, pause, json(preview.dispositions())));
            if (key.getPauseId() == null) throw new IllegalStateException("暂停写入失败");
        } else {
            var resume = (ResumeDTO) input;
            if (!resume.getPauseId().equals(row.getPauseId())) return "本次暂停已变化，请重新预览";
            key.setPauseId(row.getPauseId());
            if (mapper.finishPause(key, resume.getEvidenceRef()) != 1) throw new IllegalStateException("暂停解除失败");
        }
        clock.synchronize(key.getCompanyId(), row.getVisitId(), key.getPauseId());
        if (mapper.advance(key, row.getVersion(), row.getOpeningId()) != 1) throw new IllegalStateException("应聘版本已变化");
        return null;
    }
}
