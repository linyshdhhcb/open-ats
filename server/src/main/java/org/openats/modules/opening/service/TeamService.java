package org.openats.modules.opening.service;

import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import javax.sql.DataSource;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.opening.dto.OpeningPreviewDTO;
import org.openats.modules.opening.dto.TeamDTO;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.vo.OpeningVO;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeamService {
    private final JdbcTemplate db;
    private final OpeningAccess access;
    private final CurrentStaff identity;
    private final OpeningMapper mapper;
    private final OpeningService openings;
    private final org.openats.modules.permission.api.EmployeeAccess permissions;
    private final org.openats.modules.organization.api.EmployeeDirectory employees;

    public TeamService(DataSource source, OpeningAccess access, CurrentStaff identity,
                       OpeningMapper mapper, OpeningService openings,
                       org.openats.modules.permission.api.EmployeeAccess permissions,
                       org.openats.modules.organization.api.EmployeeDirectory employees) {
        this.permissions = permissions;
        this.employees = employees;
        db = new JdbcTemplate(source);
        this.access = access;
        this.identity = identity;
        this.mapper = mapper;
        this.openings = openings;
    }

    private static final String TEAM = "TEAM_COLLABORATE";
    private static final Set<String> GRANTS = Set.of("MEMBER","READER");
    private static ApiResponse<?> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
    private static ApiResponse<?> stale() { return ApiResponse.userErrorParam("协作状态已变化，请刷新"); }

    private boolean exists(String sql, Object... args) {
        return Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS (" + sql + ")",Boolean.class,args));
    }

    private boolean live(OpeningVO job, Long app) {
        return app == null || exists("""
                SELECT FROM t_application WHERE company_id=? AND opening_id=? AND application_id=? AND privacy_state='ACTIVE'
                """,job.getCompanyId(),job.getOpeningId(),app);
    }

    private boolean owner(OpeningVO job, Grant g) {
        return g.id().equals(job.getOwnerAssignmentId()) && g.permits(job.getDepartmentId(),"OPENING_READ")
                && (!job.isConfidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ"));
    }

    private boolean collaborator(OpeningVO job, Long app, Grant g) {
        if (!g.permits(job.getDepartmentId(),TEAM)) return false;
        if (owner(job,g)) return true;
        if (job.isConfidential()) return false;
        if (g.manager() && g.actions().contains("OPENING_READ")) return true;
        return exists("""
                SELECT FROM t_team_item WHERE company_id=? AND opening_id=? AND owner_assignment_id=?
                AND target_assignment_id=? AND closed_at IS NULL AND starts_at<=statement_timestamp()
                AND ends_at>statement_timestamp() AND (kind='MEMBER' OR (kind='READER' AND application_id=?))
                """,job.getCompanyId(),job.getOpeningId(),job.getOwnerAssignmentId(),g.id(),app)
                && board(job.getOwnerEmployeeId()) && access.grants(job.getCompanyId(),job.getOwnerEmployeeId()).stream()
                .anyMatch(source -> owner(job,source) && source.actions().contains(TEAM));
    }

    private boolean board(Long employee) {
        return employee.equals(identity.currentStaffId()) ? identity.has("application:board")
                : permissions.permitted(employees.findById(employee)).test("application:board");
    }

    private Grant allowed(OpeningVO job, Long app, Long employee) {
        if (!board(employee)) return null;
        return access.grants(job.getCompanyId(),employee).stream().filter(g -> collaborator(job,app,g))
                .sorted(Comparator.comparing(g -> !owner(job,g))).findFirst().orElse(null);
    }

    public record Job(Long departmentId,long openingId, String title, Long applicationId, Long owner, Long assignment,
                      long version, boolean manage, boolean canTransfer, boolean needsOwner, int pending) {}
    public record Overview(List<Job> jobs, List<Map<String,Object>> totals, List<Map<String,Object>> receipts) {}

    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public ApiResponse<?> overview(TeamDTO.Query query) {
        Long actor = identity.currentStaffId(), company = query.companyId();
        var grants = access.grants(company,actor);
        if (grants.isEmpty()) return denied();
        var totals = new ArrayList<Map<String,Object>>();
        grants.stream().filter(g -> g.department()!=null && g.actions().contains("DEPARTMENT_TOTALS"))
                .map(Grant::department).distinct().forEach(dept -> totals.addAll(db.queryForList("""
                    SELECT o.department_id AS department,coalesce(a.stage,'-') AS stage,
                      count(DISTINCT o.opening_id) FILTER(WHERE o.intake_status='ACCEPTING') AS openings,
                      count(a.application_id) AS applications,
                      count(*) FILTER (WHERE EXISTS (SELECT FROM t_work_deadline d JOIN t_stage_visit v USING(visit_id)
                        WHERE d.application_id=a.application_id AND v.exited_at IS NULL
                          AND d.paused_at IS NULL AND d.due_at<statement_timestamp())) AS overdue
                    FROM t_opening o LEFT JOIN t_application a ON a.company_id=o.company_id
                      AND a.opening_id=o.opening_id AND a.privacy_state='ACTIVE' AND a.terminal_at IS NULL
                    WHERE o.company_id=? AND o.department_id=? AND NOT o.confidential
                    GROUP BY o.department_id,a.stage ORDER BY stage
                    """,company,dept)));
        var jobs = new ArrayList<Job>();
        boolean board = identity.has("application:board");
        boolean transfer = identity.has("opening:reassign");
        if (board || transfer) {
            var ids = db.queryForList("""
                SELECT DISTINCT o.opening_id FROM t_opening o JOIN t_recruiting_assignment g ON g.company_id=o.company_id
                WHERE o.company_id=? AND g.employee_id=? AND g.revoked_at IS NULL AND
                  (o.owner_assignment_id=g.assignment_id OR g.role_code='R03' OR EXISTS
                  (SELECT FROM t_team_item x WHERE x.opening_id=o.opening_id AND x.target_assignment_id=g.assignment_id
                   AND x.closed_at IS NULL AND x.kind IN ('MEMBER','READER')))
                ORDER BY o.opening_id
                """,Long.class,company,actor);
            for (Long id : ids) {
                var job = mapper.find(id,false);
                boolean manage = transfer && OpeningService.authorized(job,grants,"OPENING_REASSIGN")!=null;
                var member = board ? allowed(job,null,actor) : null;
                if (manage || member!=null) {
                    boolean needs = manage && access.grants(company,job.getOwnerEmployeeId()).stream().noneMatch(g -> owner(job,g));
                    jobs.add(new Job(job.getDepartmentId(),id,job.getTitle(),null,manage ? job.getOwnerEmployeeId() : null,
                            manage ? job.getOwnerAssignmentId() : null,job.getVersion(),member!=null && owner(job,member),
                            manage,needs,member==null ? 0 : pending(job,member,null)));
                } else if (board && !job.isConfidential()) {
                    var apps = db.queryForList("""
                        SELECT DISTINCT application_id FROM t_team_item WHERE opening_id=? AND target_id=?
                          AND kind='READER' AND closed_at IS NULL
                        """,Long.class,id,actor);
                    for (Long app : apps) {
                        var reader = allowed(job,app,actor);
                        if (reader!=null && live(job,app))
                            jobs.add(new Job(job.getDepartmentId(),id,job.getTitle(),app,null,null,job.getVersion(),false,false,false,pending(job,reader,app)));
                    }
                }
            }
        }
        var authorizedIds = jobs.stream().filter(Job::canTransfer).map(Job::openingId).collect(java.util.stream.Collectors.toSet());
        var receipts = authorizedIds.isEmpty() ? List.<Map<String,Object>>of() : db.queryForList("""
                SELECT r.opening_id,r.request_id,r.completed_at,h.previous_employee_id,h.new_employee_id
                FROM t_opening_receipt r JOIN t_opening_handoff h USING(company_id,opening_id,version)
                WHERE r.company_id=? AND r.actor_id=? AND r.command='REASSIGN'
                ORDER BY r.receipt_id DESC
                """,company,actor).stream().filter(r -> authorizedIds.contains((Long)r.get("opening_id"))).limit(50).toList();
        return ApiResponse.ok(new Overview(jobs,totals,receipts));
    }

    private int pending(OpeningVO job, Grant grant, Long app) {
        return db.queryForObject("""
                SELECT count(*) FROM t_team_item x WHERE opening_id=? AND owner_assignment_id=? AND
                  (target_assignment_id=? OR (kind='COMMENT' AND actor_id<>? AND EXISTS(
                      SELECT FROM t_team_item f WHERE f.opening_id=x.opening_id AND f.kind='FOLLOW'
                      AND f.application_id IS NOT DISTINCT FROM x.application_id AND f.target_assignment_id=?
                      AND f.closed_at IS NULL AND f.created_at<=x.created_at)))
                  AND kind IN ('TASK','COMMENT','DELEGATE') AND closed_at IS NULL AND starts_at<=statement_timestamp()
                  AND (kind='TASK' OR ends_at IS NULL OR ends_at>statement_timestamp())
                  AND (CAST(? AS bigint) IS NULL OR application_id=?)
                  AND (x.application_id IS NULL OR EXISTS (SELECT FROM t_application a WHERE a.application_id=x.application_id
                    AND a.privacy_state='ACTIVE'))
                """,Integer.class,job.getOpeningId(),job.getOwnerAssignmentId(),grant.id(),identity.currentStaffId(),grant.id(),app,app);
    }

    private record Member(Long employee, String name, boolean active) {}
    public record ThreadView(boolean manage, List<?> people, List<Map<String,Object>> items, List<Long> applications, String stage) {}

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public ApiResponse<?> thread(TeamDTO.Query query) {
        Long actor=identity.currentStaffId(), app=query.applicationId();
        if (query.openingId()==null) return denied();
        var job=mapper.find(query.openingId(),false);
        if (job==null || !query.companyId().equals(job.getCompanyId()) || !live(job,app)) return denied();
        var grant=allowed(job,app,actor);
        if (grant==null) return denied();
        boolean manage=owner(job,grant);
        var members = new ArrayList<Member>();
        if (!job.isConfidential()) {
            for (var entry : db.queryForList("""
                    SELECT DISTINCT g.employee_id,e.actual_name FROM t_recruiting_assignment g JOIN t_employee e USING(employee_id)
                    WHERE g.company_id=? AND g.revoked_at IS NULL AND g.employee_id<>? AND NOT e.disabled_flag AND NOT e.deleted_flag
                    AND 'TEAM_COLLABORATE'=ANY(string_to_array(g.actions,',')) ORDER BY g.employee_id
                    """,query.companyId(),actor)) {
                var target=(Long)entry.get("employee_id");
                if (!board(target)) continue;
                var candidates=access.grants(query.companyId(),target);
                boolean active=candidates.stream().anyMatch(g -> collaborator(job,app,g));
                if (active || manage && candidates.stream().anyMatch(g -> g.permits(job.getDepartmentId(),TEAM)))
                    members.add(new Member(target,(String)entry.get("actual_name"),active));
            }
        }
        var items=db.queryForList("""
                SELECT item_id AS id,kind,actor_id AS actor,target_id AS target,body,starts_at,ends_at,
                       version,closed_at,closed_by,
                       (starts_at<=statement_timestamp() AND (ends_at IS NULL OR ends_at>statement_timestamp())) AS active,
                       (kind='TASK' AND closed_at IS NULL AND ends_at<statement_timestamp()) AS overdue
                  FROM t_team_item WHERE company_id=? AND opening_id=? AND owner_assignment_id=?
                    AND application_id IS NOT DISTINCT FROM CAST(? AS bigint)
                    AND (kind='COMMENT' OR actor_id=? OR target_id=? OR (? AND kind<>'FOLLOW'))
                  ORDER BY item_id DESC
                """,query.companyId(),job.getOpeningId(),job.getOwnerAssignmentId(),app,actor,actor,manage);
        // Resolve the actual work behind a delegation only after checking both live grants.
        for (var item:items) {
            if (!"DELEGATE".equals(item.get("kind")) || item.get("closed_at")!=null || !Boolean.TRUE.equals(item.get("active"))) continue;
            Long source=(Long)item.get("actor");
            var original=allowed(job,app,source);
            if (original==null || !exists("""
                    SELECT FROM t_team_item WHERE item_id=? AND assignment_id=? AND closed_at IS NULL
                    """,item.get("id"),original.id())) {
                item.put("active",false);
                continue;
            }
            var tasks=db.queryForList("""
                    SELECT body,version FROM t_team_item WHERE item_id=? AND opening_id=? AND kind='TASK'
                    AND target_assignment_id=? AND closed_at IS NULL
                    AND application_id IS NOT DISTINCT FROM CAST(? AS bigint)
                    """,Long.valueOf((String)item.get("body")),job.getOpeningId(),original.id(),app);
            if (tasks.isEmpty()) item.put("active",false);
            else {
                item.put("taskBody",tasks.get(0).get("body"));
                item.put("taskVersion",tasks.get(0).get("version"));
            }
        }
        var apps=allowed(job,null,actor)!=null ? db.queryForList("""
                SELECT application_id FROM t_application WHERE company_id=? AND opening_id=? AND privacy_state='ACTIVE'
                ORDER BY application_id DESC
                """,Long.class,query.companyId(),job.getOpeningId()) : List.<Long>of();
        String stage=app==null ? null : db.queryForObject("""
                SELECT stage FROM t_application WHERE company_id=? AND opening_id=? AND application_id=? AND privacy_state='ACTIVE'
                """,String.class,job.getCompanyId(),job.getOpeningId(),app);
        if (manage) for (var item:items) {
            if ("TASK".equals(item.get("kind")) && item.get("closed_at")==null) {
                var handler=allowed(job,app,(Long)item.get("target"));
                item.put("unassigned",handler==null || !exists("SELECT FROM t_team_item WHERE item_id=? AND target_assignment_id=?",
                        item.get("id"),handler.id()));
            }
        }
        return ApiResponse.ok(new ThreadView(manage,members,items,apps,stage));
    }

    private OpeningVO lock(Long id, Long application, Long target) {
        var job=mapper.find(id,false);
        if (job==null || !access.lockForWrite(job.getCompanyId(),job.getDepartmentId(),identity.currentStaffId(),target))
            return null;
        var locked=mapper.find(id,true);
        if (locked==null || !job.getCompanyId().equals(locked.getCompanyId())
                || !job.getDepartmentId().equals(locked.getDepartmentId()) || !live(locked,application)) return null;
        return locked;
    }

    private static String digest(TeamDTO.Write data) {
        try {
            var json=new com.fasterxml.jackson.databind.ObjectMapper().registerModule(
                    new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(data)));
        } catch (Exception error) { throw new IllegalStateException(error); }
    }

    private boolean within(Long assignment, Instant until) {
        return exists("""
                SELECT FROM t_recruiting_assignment WHERE assignment_id=? AND revoked_at IS NULL
                  AND (valid_until IS NULL OR valid_until>=?)
                """,assignment,Timestamp.from(until));
    }

    @Transactional
    public ApiResponse<?> write(TeamDTO.Write input) {
        Long actor=identity.currentStaffId(), app=input.applicationId();
        Long target=input.target()==null ? actor : input.target();
        var job=lock(input.openingId(),app,target);
        if (job==null) return denied();
        var source=allowed(job,app,actor);
        if (source==null || "CLOSED".equals(job.getIntakeStatus())) return denied();
        boolean grant=GRANTS.contains(input.kind());
        boolean own=owner(job,source);
        if (grant && (!own || job.isConfidential() || actor.equals(target)
                || ("READER".equals(input.kind()) != (app!=null)))) return denied();
        if ("TASK".equals(input.kind()) && !own) return denied();
        if ("FOLLOW".equals(input.kind()) && !actor.equals(target)) return denied();
        Long company=job.getCompanyId();
        Grant receiver=grant ? access.grants(company,target).stream()
                .filter(g->g.permits(job.getDepartmentId(),TEAM)).findFirst().orElse(null) : allowed(job,app,target);
        if (receiver==null || !board(target)) return denied();
        if (("TASK".equals(input.kind()) || "DELEGATE".equals(input.kind())) && input.endsAt()!=null
                && !owner(job,receiver) && !receiver.manager() && !exists("""
                    SELECT FROM t_team_item WHERE opening_id=? AND owner_assignment_id=? AND target_assignment_id=?
                      AND closed_at IS NULL AND starts_at<=statement_timestamp() AND ends_at>=?
                      AND (kind='MEMBER' OR (kind='READER' AND application_id=?))
                    """,job.getOpeningId(),job.getOwnerAssignmentId(),receiver.id(),Timestamp.from(input.endsAt()),app))
            return denied();
        String hash=digest(input);
        var prior=db.queryForList("""
                SELECT item_id,digest,assignment_id,target_assignment_id,owner_assignment_id,closed_at
                FROM t_team_item WHERE company_id=? AND actor_id=? AND request_id=?
                """,company,actor,input.requestId());
        if (!prior.isEmpty()) {
            var old=prior.get(0);
            if (!hash.equals(old.get("digest")) || !source.id().equals(old.get("assignment_id"))
                    || !receiver.id().equals(old.get("target_assignment_id")) || old.get("closed_at")!=null
                    || !job.getOwnerAssignmentId().equals(old.get("owner_assignment_id"))) return stale();
            return ApiResponse.ok(old.get("item_id"));
        }
        if (!job.getVersion().equals(input.expectedVersion())) return stale();
        Instant start=input.startsAt()==null ? Instant.now() : input.startsAt(), end=input.endsAt();
        boolean delegate="DELEGATE".equals(input.kind());
        if (grant || delegate || "TASK".equals(input.kind())) {
            if (end==null || !end.isAfter(start) || !end.isAfter(Instant.now())
                    || !within(source.id(),end) || !within(receiver.id(),end)) return stale();
        } else if (input.startsAt()!=null || end!=null) return stale();
        String body=Objects.toString(input.body(),"").strip();
        if (("COMMENT".equals(input.kind()) || "TASK".equals(input.kind())) && body.isBlank()) return stale();
        if (delegate) {
            if (exists("""
                    SELECT FROM t_team_item WHERE opening_id=? AND kind='DELEGATE' AND body=?
                    AND closed_at IS NULL AND starts_at<? AND ends_at>?
                    """,job.getOpeningId(),body,Timestamp.from(end),Timestamp.from(start))) return stale();
            if (actor.equals(target) || !body.matches("[1-9][0-9]{0,17}") || !exists("""
                    SELECT FROM t_team_item WHERE item_id=? AND kind='TASK' AND closed_at IS NULL
                    AND target_assignment_id=? AND opening_id=? AND owner_assignment_id=?
                    AND application_id IS NOT DISTINCT FROM CAST(? AS bigint) AND starts_at<=? AND ends_at>=?
                    """,Long.valueOf(body),source.id(),job.getOpeningId(),job.getOwnerAssignmentId(),app,
                    Timestamp.from(start),Timestamp.from(end))) return denied();
        }
        if (grant && exists("""
                SELECT FROM t_team_item WHERE opening_id=? AND kind=? AND target_id=? AND closed_at IS NULL
                  AND application_id IS NOT DISTINCT FROM CAST(? AS bigint) AND starts_at<? AND ends_at>?
                """,job.getOpeningId(),input.kind(),target,app,Timestamp.from(end),Timestamp.from(start))) return stale();
        if (input.replaceTask()!=null || input.taskVersion()!=null) {
            if (!"TASK".equals(input.kind()) || input.replaceTask()==null || input.taskVersion()==null
                    || !exists("""
                        SELECT FROM t_team_item WHERE item_id=? AND version=? AND kind='TASK' AND opening_id=?
                        AND owner_assignment_id=? AND closed_at IS NULL
                        AND application_id IS NOT DISTINCT FROM CAST(? AS bigint)
                        """,input.replaceTask(),input.taskVersion(),job.getOpeningId(),job.getOwnerAssignmentId(),app))
                return stale();
        }
        var result=db.queryForList("""
                INSERT INTO t_team_item(company_id,opening_id,application_id,owner_assignment_id,actor_id,assignment_id,
                  target_id,target_assignment_id,kind,body,starts_at,ends_at,request_id,digest)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT DO NOTHING RETURNING item_id
                """,Long.class,company,job.getOpeningId(),app,job.getOwnerAssignmentId(),actor,source.id(),target,
                receiver.id(),input.kind(),body,Timestamp.from(start),end==null ? null : Timestamp.from(end),input.requestId(),hash);
        if (result.isEmpty()) return stale();
        if (input.replaceTask()!=null) {
            int replaced=db.update("""
                    UPDATE t_team_item SET version=version+1,closed_at=statement_timestamp(),closed_by=?
                    WHERE item_id=? AND version=? AND closed_at IS NULL
                    """,actor,input.replaceTask(),input.taskVersion());
            if (replaced!=1) throw new IllegalStateException("Task changed during replacement");
            endDelegation(job.getOpeningId(),input.replaceTask(),actor);
        }
        return ApiResponse.ok(result.get(0));
    }

    @Transactional
    public ApiResponse<?> close(TeamDTO.Close input) {
        Long actor=identity.currentStaffId(),app=input.applicationId();
        var job=lock(input.openingId(),app,actor);
        if (job==null) return denied();
        var grant=allowed(job,app,actor);
        if (grant==null) return denied();
        var rows=db.queryForList("""
                SELECT kind,actor_id,target_assignment_id,target_id,starts_at,closed_by,version FROM t_team_item
                WHERE item_id=? AND opening_id=? AND owner_assignment_id=?
                AND application_id IS NOT DISTINCT FROM CAST(? AS bigint) FOR UPDATE
                """,input.itemId(),input.openingId(),job.getOwnerAssignmentId(),app);
        if (rows.size()!=1) return denied();
        var row=rows.get(0);
        String kind=(String)row.get("kind");
        if (kind.equals("COMMENT")) return denied();
        boolean mine=actor.equals(row.get("actor_id"));
        if (kind.equals("TASK")) {
            if (((Timestamp)row.get("starts_at")).toInstant().isAfter(Instant.now())) return denied();
            if (!grant.id().equals(row.get("target_assignment_id"))) {
                var delegator=allowed(job,app,(Long)row.get("target_id"));
                if (delegator==null || !delegator.id().equals(row.get("target_assignment_id")) || !exists("""
                    SELECT FROM t_team_item WHERE kind='DELEGATE' AND body=? AND assignment_id=?
                    AND target_assignment_id=? AND closed_at IS NULL AND starts_at<=statement_timestamp()
                    AND ends_at>statement_timestamp() AND opening_id=? AND owner_assignment_id=?
                    """,input.itemId().toString(),delegator.id(),grant.id(),job.getOpeningId(),job.getOwnerAssignmentId()))
                    return denied();
            }
        } else if (!mine && !(owner(job,grant) && GRANTS.contains(kind))) return denied();
        if (row.get("closed_by")!=null)
            return actor.equals(row.get("closed_by")) && input.version()+1==(Long)row.get("version") ? ApiResponse.ok() : stale();
        if (db.update("""
                UPDATE t_team_item SET version=version+1,closed_at=statement_timestamp(),closed_by=?
                WHERE item_id=? AND version=? AND closed_at IS NULL
                """,actor,input.itemId(),input.version())!=1) return stale();
        if (GRANTS.contains(kind)) {
            // An expired delegation must not spring back when the member is invited again.
            db.update("""
                    UPDATE t_team_item SET version=version+1,closed_at=statement_timestamp(),closed_by=?
                    WHERE opening_id=? AND owner_assignment_id=? AND closed_at IS NULL
                    AND kind IN ('DELEGATE','FOLLOW') AND (actor_id=? OR target_id=?)
                    AND (CAST(? AS bigint) IS NULL OR application_id=?)
                    """,actor,job.getOpeningId(),job.getOwnerAssignmentId(),row.get("target_id"),row.get("target_id"),app,app);
        }
        if (kind.equals("TASK")) endDelegation(input.openingId(),input.itemId(),actor);
        return ApiResponse.ok();
    }

    private void endDelegation(Long opening, Long task, Long actor) {
        db.update("""
                UPDATE t_team_item SET version=version+1,closed_at=statement_timestamp(),closed_by=?
                WHERE opening_id=? AND kind='DELEGATE' AND body=? AND closed_at IS NULL
                """,actor,opening,task.toString());
    }

    public record Outcome(long openingId, boolean allowed, List<String> reasons, String state) {}

    // No outer transaction. OpeningService owns the locks, blockers and durable per-opening receipt.
    public ApiResponse<?> handoff(TeamDTO.Batch batch) {
        if (batch.items().stream().map(i -> i.getOpeningId()).distinct().count()!=batch.items().size()) return stale();
        var items = new ArrayList<Outcome>();
        for (var item : batch.items()) {
            Long id = item.getOpeningId();
            if (batch.preview()) {
                var preview = new OpeningPreviewDTO();
                preview.setOpeningId(id);
                preview.setPreviousAssignmentId(item.getPreviousAssignmentId());
                preview.setExpectedVersion(item.getExpectedVersion());
                preview.setOwnerEmployeeId(item.getOwnerEmployeeId());
                var response = openings.changePreview(preview);
                var view = response.getData();
                items.add(new Outcome(id, view!=null && view.allowed(), view==null ? List.of(response.getMsg()) :
                        view.blockers(), "PREVIEW"));
            } else {
                item.setRequestId(batch.batchId()+"-"+id);
                try {
                    var response = openings.reassign(item);
                    items.add(new Outcome(id,response.getOk(),response.getOk()?List.of():List.of(response.getMsg()),
                            response.getOk() ? "DONE" : "RECHECK"));
                } catch (org.springframework.dao.DataAccessException | org.springframework.transaction.TransactionException error) {
                    items.add(new Outcome(id,false,List.of(),"UNKNOWN"));
                }
            }
        }
        return ApiResponse.ok(items);
    }
}
