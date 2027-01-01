package org.openats.modules.workbench.service;

import java.time.Instant;
import java.util.*;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.openats.modules.workbench.dto.WorkbenchQueryDTO;
import org.openats.modules.workbench.dto.WorkDeadlineDTO;
import org.openats.modules.workbench.mapper.WorkbenchMapper;
import org.openats.modules.workbench.mapper.WorkbenchMapper.Fact;
import org.openats.modules.workbench.vo.WorkItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
public class WorkbenchService {
    private final CurrentStaff staff;
    private final EmployeeDirectory directory;
    private final EmployeeAccess access;
    private final OpeningAccess recruiting;
    private final WorkbenchMapper mapper;
    private final org.openats.modules.offer.api.ReviewQueue reviews;
    private final org.openats.modules.application.api.PrivacyQueue privacy;

    public record Counts(long pending, long overdue, long done) {}
    public record Owner(Long id, String name) {}
    public record Page(List<WorkItem> list, long total, Counts counts, List<WorkItem> calendar,
                       boolean canViewTeam, List<Owner> owners) {}

    private record Scope(Long company, List<Grant> grants, List<Grant> managers) {}

    public ApiResponse<Page> queryPage(WorkbenchQueryDTO input) {
        Long actor = staff.currentStaffId();
        if (actor == null) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        if (input.from()!=null && input.to()!=null && !input.from().isBefore(input.to()))
            return ApiResponse.userErrorParam("结束时间应晚于开始时间");
        boolean team = "TEAM".equals(input.scope());
        var scopes = scopes(actor, input.companyId(), staff::has);
        boolean managed = scopes.stream().anyMatch(s -> !s.managers().isEmpty());
        if (team && !managed) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        boolean remind = team && staff.has("workbench:remind");
        var items = collect(actor, scopes, team).stream()
                .map(row -> row.forDisplay(team,remind && !actor.equals(row.ownerId()))).toList();
        var owners = items.stream().map(item -> new Owner(item.ownerId(), item.ownerName())).distinct()
                .sorted(Comparator.comparing(Owner::id)).toList();
        var filtered = items.stream().filter(item -> matches(item, input)).toList();
        long done = filtered.stream().filter(row -> "DONE".equals(row.status())).count();
        long overdue = filtered.stream().filter(row -> "OVERDUE".equals(row.status())).count();
        var counts = new Counts(filtered.size()-done,overdue,done);
        var selected = filtered.stream().filter(row -> input.status()==null || row.status().equals(input.status())
                || "PENDING".equals(input.status()) && "OVERDUE".equals(row.status())).toList();
        int size = input.pageSize();
        var list = selected.stream().skip((long)(input.pageNum()-1)*size).limit(size).toList();
        var calendar = selected.stream().filter(row -> row.calendarTime()!=null).toList();
        return ApiResponse.ok(new Page(list, selected.size(), counts, calendar, managed, owners));
    }

    private boolean matches(WorkItem item, WorkbenchQueryDTO q) {
        if (q.itemKey()!=null && !q.itemKey().equals(item.itemKey())) return false;
        if (q.kind()!=null && !q.kind().equals(item.kind())) return false;
        if (q.ownerId()!=null && !q.ownerId().equals(item.ownerId())) return false;
        Instant date = item.calendarTime();
        if (q.from()!=null && (date==null || date.isBefore(q.from()))) return false;
        if (q.to()!=null && (date==null || !date.isBefore(q.to()))) return false;
        if (q.keyword()==null || q.keyword().isBlank()) return true;
        String term = q.keyword().strip().toLowerCase(Locale.ROOT);
        return java.util.stream.Stream.of(item.ownerName(),item.openingTitle(),item.candidateName(),item.applicationId())
                .filter(Objects::nonNull).anyMatch(value -> value.toString().toLowerCase(Locale.ROOT).contains(term));
    }

    /** For internal reminders only. Never accept a caller-supplied actor at the HTTP boundary. */
    public List<WorkItem> items(Long actor, Long company, boolean team) {
        if (actor==null) return List.of();
        return collect(actor, scopes(actor, company, permissions(actor)), team);
    }

    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
    public WorkItem managedItem(Long company, String itemKey, Long owner) {
        var actor = staff.currentStaffId();
        if (actor == null || owner == null || actor.equals(owner) || !staff.has("workbench:remind")
                || mapper.lockCompany(company) == null) return null;
        var visible = items(actor,company,true).stream().filter(row -> row.ownerId().equals(owner)
                && row.itemKey().equals(itemKey) && row.canAct()).findFirst().orElse(null);
        if (visible==null || mapper.lockApplication(company,visible.applicationId())==null) return null;
        return items(owner,company,false).stream().filter(row -> row.itemKey().equals(itemKey) && row.canAct())
                .findFirst().orElse(null);
    }

    @Transactional
    public ApiResponse<Void> deadline(WorkDeadlineDTO input) {
        var item = managedItem(input.companyId(),input.itemKey(),input.ownerId());
        if (item==null || !item.internalDeadline()) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        if (!input.dueAt().isAfter(Instant.now()) || !WorkingHours.accepts(input.dueAt()))
            return ApiResponse.userErrorParam("请选择未来的北京时间周一至周五 09:00 至 18:00");
        if (input.dueAt().equals(item.dueAt())) return ApiResponse.ok();
        if (!Objects.equals(input.expectedDueAt(),item.dueAt())
                || mapper.setDeadline(item,input.dueAt(),WorkingHours.VERSION,staff.currentStaffId())!=1)
            return ApiResponse.userErrorParam("期限已更改，请刷新后重试");
        return ApiResponse.ok();
    }

    private List<Scope> scopes(Long actor, Long company, Predicate<String> allowed) {
        var result = new ArrayList<Scope>();
        for (Long id : mapper.companies(actor,company)) {
            var grants = recruiting.grants(id,actor);
            if (grants.isEmpty()) continue;
            var managers = grants.stream().filter(g -> g.manager() && g.actions().contains("OPENING_READ")
                    && allowed.test("opening:query")).toList();
            result.add(new Scope(id, grants, managers));
        }
        return result;
    }

    private Predicate<String> permissions(Long actor) {
        if (actor.equals(staff.currentStaffId())) return staff::has;
        return access.permitted(directory.findById(actor));
    }

    private List<WorkItem> collect(Long actor, List<Scope> scopes, boolean team) {
        var result = new TreeMap<String,WorkItem>();
        var menus = new HashMap<Long,Predicate<String>>();
        Instant now = Instant.now();
        for (Scope scope : scopes) {
            if (team && scope.managers().isEmpty()) continue;
            for (var task : privacy.current(scope.company(),actor,team)) {
                String key = (task.retention() ? "RETENTION-" : "PRIVACY-")+task.request()+"-"+task.version();
                String status = task.done() ? "DONE" : now.isBefore(task.due()) ? "PENDING" : "OVERDUE";
                result.put(key,new WorkItem(key,scope.company(),"PRIVACY",status,task.owner(),null,null,
                        "#"+task.request(),null,null,null,null,null,null,task.due(),null,null,null,null,null,
                        !team && !task.done(),null,false,false,false,null));
            }
            if (!team && actor.equals(staff.currentStaffId()) && staff.has("offer:review")
                    && scope.grants().stream().anyMatch(g -> g.actions().contains("OFFER_APPROVE"))) {
                for (var t : reviews.currentReviews(scope.company())) {
                    String key = "APPROVE-"+t.offerId()+"-"+t.roundNo()+"-"+t.taskVersion();
                    result.put(key,new WorkItem(key,scope.company(),"OFFER","PENDING",actor,null,
                            null,t.title(),null,null,null,null,null,null,null,null,null,t.roundNo(),t.offerId(),
                            null,true,null,false,false,false,null));
                }
            }
            var rows = mapper.facts(actor,scope.company(),team,scope.managers());
            var grants = team ? recruiting.activeAssignments(scope.company(),rows.stream()
                    .map(Fact::assignmentId).distinct().toList()) : scope.grants().stream()
                    .collect(java.util.stream.Collectors.toMap(Grant::id, g -> g));
            for (Fact row : rows) {
                var grant = grants.get(row.assignmentId());
                String kind = kind(row.source());
                if (team && ("OFFER".equals(kind) || "ARRIVAL".equals(kind)) &&
                        (!menus.computeIfAbsent(actor,this::permissions).test("offer:query") ||
                         scope.managers().stream().noneMatch(g -> g.permits(row.departmentId(),"OFFER_REASSIGN"))))
                    continue;
                if (grant==null) continue;
                var menu = menus.computeIfAbsent(row.ownerId(),this::permissions);
                if (!visible(row,grant,menu)) continue;
                boolean canScreen = ("SCREENING".equals(row.source()) || "SUPPLEMENT".equals(row.source()))
                        && canReviewResume(grant,menu);
                var item = item(scope.company(),row,kind,now,canScreen);
                // One meeting can appear as both organiser and participant for the same person.
                String key = "INTERVIEW".equals(kind) && row.interviewId()!=null
                        ? "MEETING-" + row.interviewId() + "-" + row.ownerId() : item.itemKey();
                if ("PARTICIPATE".equals(row.source())) result.putIfAbsent(key,item);
                else result.put(key,item);
            }
        }
        return result.values().stream().sorted(Comparator.comparing(WorkItem::calendarTime,
                Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(WorkItem::itemKey)).toList();
    }

    private static String kind(String source) {
        return switch (source) {
            case "ASSESS" -> "SCREENING";
            case "PARTICIPATE", "SCHEDULE" -> "INTERVIEW";
            case "DRAFT", "RESPOND", "RELEASE" -> "OFFER";
            default -> source;
        };
    }

    private static boolean visible(Fact row, Grant grant, Predicate<String> menu) {
        if (grant.department()!=null && !grant.department().equals(row.departmentId())) return false;
        var rights = grant.actions();
        if ("PARTICIPATE".equals(row.source()) || "REVIEW".equals(row.source())) {
            return rights.contains("INTERVIEW_RESULT") && menu.test("interview:query")
                    && (!"REVIEW".equals(row.source()) || menu.test("interview:result"));
        }
        if (row.confidential() && !rights.contains("OPENING_CONFIDENTIAL_READ")) return false;
        if ("ASSESS".equals(row.source()))
            return menu.test("application:board") && (grant.manager() || rights.contains("APPLICATION_READ") || rights.contains("SCREEN_EVALUATE"));
        if (grant.manager()) return false;
        if (row.offerId()!=null) {
            if (!menu.test("offer:query") || !menu.test("offer:detail") || !rights.contains("OFFER_READ")) return false;
            return switch (row.source()) {
                case "DRAFT" -> rights.contains("OFFER_ISSUE") && menu.test("offer:issue");
                case "RESPOND" -> rights.contains("OFFER_RESPOND") && menu.test("offer:respondOffline");
                case "RELEASE" -> rights.contains("OFFER_RELEASE") && menu.test("offer:confirmRelease");
                case "ARRIVAL" -> rights.contains("OFFER_ARRIVAL") && menu.test("offer:confirmArrival");
                default -> false;
            };
        }
        if (!rights.containsAll(List.of("OPENING_READ","APPLICATION_READ"))) return false;
        return switch (row.source()) {
            case "INTERVIEW", "SCHEDULE" -> rights.contains("INTERVIEW_SCHEDULE") && menu.test("interview:query")
                    && ("INTERVIEW".equals(row.source()) || menu.test("interview:schedule") && menu.test("application:board")
                    && menu.test("opening:query"));
            case "SCREENING", "SUPPLEMENT" -> menu.test("application:board") && menu.test("application:advance")
                    && rights.contains("APPLICATION_ADVANCE") && ("SCREENING".equals(row.source())
                    || canReviewResume(grant,menu));
            default -> false;
        };
    }

    private static boolean canReviewResume(Grant grant, Predicate<String> menu) {
        return menu.test("application:query") && grant.actions().contains("RESUME_READ") && grant.fields().contains("CONTACT");
    }

    private static WorkItem item(Long company, Fact row, String kind, Instant now, boolean canScreen) {
        String status = row.done() ? "DONE" : row.dueAt()!=null && !now.isBefore(row.dueAt()) ? "OVERDUE" : "PENDING";
        boolean action = !row.done() && !row.paused() && !"PARTICIPATE".equals(row.source());
        Long remaining = action && row.dueAt()!=null && !"ARRIVAL".equals(kind)
                ? (WorkingHours.remaining(now,row.dueAt())+59999)/60000 : null;
        return new WorkItem(row.source()+"-"+row.objectId(),company,kind,status,row.ownerId(),row.ownerName(),
                row.openingId(),row.title(),row.applicationId(),row.candidateName(),row.visitId(),row.flowVersion(),row.stage(),
                row.scheduledAt(),row.dueAt(),row.interviewId(),row.participationId(),row.roundNo(),row.offerId(),row.taskId(),
                action,row.openedAt(),canScreen,false,false,remaining);
    }
}
