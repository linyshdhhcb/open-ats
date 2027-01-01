package org.openats.modules.application.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.mapper.ScreenMapper;
import org.openats.modules.application.mapper.ScreenMapper.*;
import org.openats.modules.application.dto.ScreenDTO.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ScreenService {
    private static final List<String> FIELDS = List.of("应届","工作经验不足三年","工作经验三至五年","工作经验五年以上",
            "相关专业","相关项目经验","带队经验","数据分析","软件开发","产品设计","运营","销售","客户服务","外语能力","持有岗位要求证书");
    private final ScreenMapper mapper;
    private final ApplicationMapper applications;
    private final CurrentStaff staff;
    private final ApplicationAccess openings;
    private final OpeningAccess recruiting;

    public record Evaluation(Long taskId, Long employeeId, boolean replaced, boolean submitted, boolean drafted, Integer score, String comment) {}
    public record History(Round round, List<Evaluation> evaluations) {}
    public record Panel(Long companyId, Long departmentId, Long visitId, Long resumeId, List<String> fields, List<History> history) {}
    public record Work(Long taskId, Long version, int roundNo, String summary, Integer score, String comment, boolean submitted) {}

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private Context owner(Long id) {
        if (!staff.has("application:board") || !staff.has("application:query")) return null;
        var scope = openings.applicationScope(applications.opening(id), ApplicationAccess.Operation.ADVANCE);
        if (scope == null || scope.restricted() || !scope.contact() || !scope.advance()) return null;
        if (applications.lockApplication(scope.companyId(),id) == null) return null;
        var ctx = mapper.context(id);
        return ctx != null && ctx.ownerId().equals(scope.actorId()) ? ctx : null;
    }

    public ApiResponse<Panel> panel(Long id) {
        var ctx = owner(id);
        if (ctx == null) return denied();
        var history = mapper.rounds(ctx.visitId()).stream().map(r -> {
            var tasks = mapper.tasks(r.roundId());
            boolean ready = tasks.stream().filter(t -> t.replacedAt()==null).allMatch(t -> t.submittedAt()!=null);
            var evaluations = tasks.stream().map(t -> {
                boolean done = t.submittedAt()!=null;
                return new Evaluation(t.taskId(),t.employeeId(),t.replacedAt()!=null,done,!done && t.version()>1,
                        ready && done ? t.score() : null,ready && done ? t.commentText() : null);
            }).toList();
            return new History(r,evaluations);
        }).toList();
        return ApiResponse.ok(new Panel(ctx.companyId(),ctx.departmentId(),ctx.visitId(),ctx.resumeId(),FIELDS,history));
    }

    private boolean eligible(Context ctx, Long employee, Long assignment) {
        if (ctx.ownerId().equals(employee)) return false;
        return recruiting.grants(ctx.companyId(),employee).stream()
                .anyMatch(g -> g.id().equals(assignment) && eligible(ctx,g));
    }

    private boolean eligible(Context ctx, OpeningAccess.Grant g) {
        return (g.department()==null || g.department().equals(ctx.departmentId()))
                && (g.manager() || g.actions().contains("APPLICATION_READ") || g.actions().contains("SCREEN_EVALUATE"))
                && (!ctx.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ"));
    }

    public ApiResponse<Void> dispatch(Dispatch input) {
        var ctx = owner(input.applicationId());
        if (ctx == null) return denied();
        if (!ctx.visitId().equals(input.visitId()) || !ctx.resumeId().equals(input.resumeId()))
            return ApiResponse.userErrorParam("材料或阶段已更新，请重新核准");
        var rounds = mapper.rounds(ctx.visitId());
        var last = rounds.isEmpty() ? null : rounds.get(0);
        if (!input.roundId().equals(last==null ? 0L : last.roundId()))
            return ApiResponse.userErrorParam("评估轮次已更新");
        Map<Long,Long> selected = new LinkedHashMap<>();
        for (Long employee : input.employees()) {
            var grant = recruiting.grants(ctx.companyId(),employee).stream().filter(g -> eligible(ctx,g)).findFirst();
            if (employee.equals(ctx.ownerId()) || grant.isEmpty() || selected.put(employee,grant.get().id())!=null)
                return ApiResponse.userErrorParam("请选择不同的有效评估人，负责人不能自评");
        }
        Long round;
        if (input.replaceTask()!=null) {
            if (last==null || last.decision()!=null || !ctx.resumeId().equals(last.resumeId()) || selected.size()!=1)
                return denied();
            var tasks = mapper.tasks(last.roundId());
            if (tasks.stream().anyMatch(t -> selected.containsKey(t.employeeId()))
                    || tasks.stream().noneMatch(t -> t.taskId().equals(input.replaceTask()))
                    || mapper.replace(input.replaceTask())!=1)
                return ApiResponse.userErrorParam("任务已提交、已改派或人员重复");
            round = last.roundId();
        } else {
            if (last!=null && ctx.resumeId().equals(last.resumeId()))
                return ApiResponse.userErrorParam("请等待新材料或改派现有任务");
            if (!input.approved() || input.summary()==null || input.summary().isEmpty()
                    || !FIELDS.containsAll(input.summary())) return ApiResponse.userErrorParam("请核准匿名摘要");
            round = mapper.create(ctx,rounds.size()+1,String.join(" · ",new LinkedHashSet<>(input.summary())),ctx.ownerId());
        }
        selected.forEach((employee,assignment) -> mapper.assign(round,employee,assignment,ctx.ownerId()));
        return ApiResponse.ok();
    }

    private Task ownTask(Context ctx, Round round, Long actor) {
        if (round.decision()!=null || !ctx.resumeId().equals(round.resumeId())) return null;
        return mapper.tasks(round.roundId()).stream().filter(t -> actor.equals(t.employeeId()) && t.replacedAt()==null
                && eligible(ctx,actor,t.assignmentId())).findFirst().orElse(null);
    }

    public ApiResponse<List<Work>> mine() {
        Long actor = staff.currentStaffId();
        var result = new ArrayList<Work>();
        for (Long id : mapper.mine(actor)) {
            var ctx = mapper.context(id);
            if (ctx==null) continue;
            var rounds = mapper.rounds(ctx.visitId());
            if (rounds.isEmpty()) continue;
            var round = rounds.get(0);
            var task = ownTask(ctx,round,actor);
            if (task!=null) result.add(new Work(task.taskId(),task.version(),round.roundNo(),round.approvedSummary(),
                    task.score(),task.commentText(),task.submittedAt()!=null));
        }
        return ApiResponse.ok(result);
    }

    public ApiResponse<Void> rate(Rating input) {
        Long actor = staff.currentStaffId();
        Long id = mapper.assigned(input.taskId(),actor);
        if (id==null) return denied();
        var initial = mapper.context(id);
        if (initial==null || !recruiting.lockForWrite(initial.companyId(),initial.departmentId(),actor,actor)
                || applications.lockApplication(initial.companyId(),id)==null) return denied();
        var ctx = mapper.context(id);
        if (ctx==null) return denied();
        var rounds = mapper.rounds(ctx.visitId());
        if (rounds.isEmpty()) return denied();
        var task = ownTask(ctx,rounds.get(0),actor);
        if (task==null || !task.taskId().equals(input.taskId())) return denied();
        if (input.submit() && (input.score()==null || input.comment()==null || input.comment().isBlank()))
            return ApiResponse.userErrorParam("提交时请评分并填写评语");
        if (mapper.rate(task.taskId(),input.version(),input.score(),input.comment(),input.submit())!=1)
            return ApiResponse.userErrorParam("评分已更新或提交，请刷新");
        return ApiResponse.ok();
    }

    public ApiResponse<Void> review(Review input) {
        var ctx = owner(input.applicationId());
        if (ctx==null) return denied();
        var rounds = mapper.rounds(ctx.visitId());
        if (rounds.isEmpty()) return denied();
        var round = rounds.get(0);
        if (!round.roundId().equals(input.roundId()) || !ctx.resumeId().equals(round.resumeId())) return denied();
        var tasks = mapper.tasks(round.roundId()).stream().filter(t -> t.replacedAt()==null).toList();
        if (tasks.isEmpty() || tasks.stream().anyMatch(t -> ctx.ownerId().equals(t.employeeId())
                || !"RETURN".equals(input.decision()) && t.submittedAt()==null))
            return ApiResponse.userErrorParam("请等待独立评分完成或退回补件");
        if (mapper.review(round.roundId(),input.decision(),input.basis().strip(),ctx.ownerId())!=1)
            return ApiResponse.userErrorParam("已复核，请刷新");
        return ApiResponse.ok();
    }
}
