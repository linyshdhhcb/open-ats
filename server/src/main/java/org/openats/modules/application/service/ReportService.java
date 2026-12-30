package org.openats.modules.application.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.ReportDTO;
import org.openats.modules.application.mapper.ReportMapper;
import org.openats.modules.application.mapper.ReportMapper.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.ApplicationAccess.ReportJob;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(isolation=Isolation.REPEATABLE_READ)
public class ReportService {
    private final CurrentStaff staff;
    private final ApplicationAccess openings;
    private final ReportMapper mapper;
    private static final ObjectMapper JSON = new ObjectMapper();

    public record Filters(List<ReportJob> jobs,List<Option> companies,List<Option> departments) {}
    public record Stage(String metric,long applications,long visits,long seconds,long net,long ongoing) {}
    public record Cycle(Long application,Long opening,Long seat,@JsonFormat(shape=JsonFormat.Shape.STRING) LocalDate opened,@JsonFormat(shape=JsonFormat.Shape.STRING) LocalDate accepted,Long days,
                        @JsonFormat(shape=JsonFormat.Shape.STRING) LocalDate arrived,@JsonFormat(shape=JsonFormat.Shape.STRING) Instant verified,@JsonFormat(shape=JsonFormat.Shape.STRING) Instant released) {}
    public record Line(Long id,Long opening,@JsonFormat(shape=JsonFormat.Shape.STRING) LocalDate applied,String stage,String referral,String source,
                       @JsonFormat(shape=JsonFormat.Shape.STRING) LocalDate accepted,@JsonFormat(shape=JsonFormat.Shape.STRING) LocalDate terminal,Long days,List<Visit> visits) {}
    public record Detail(List<Line> lines,List<Cycle> fills) {}
    public record Summary(long people,long applications,long interviews,Double interviewRate,long accepted,
                          long referred,long disputed,long referralAccepted,long referralArrived,
                          long fills,long arrivals,Double averageAcceptDays,
                          List<Stage> stages,List<Work> workload) {}
    public record Version(Long id,@JsonFormat(shape=JsonFormat.Shape.STRING) Instant cutoff,int rule,Summary result) {}
    public record Report(@JsonFormat(shape=JsonFormat.Shape.STRING) Instant cutoff,int rule,Summary result,List<Version> history,boolean detail) {}

    public ApiResponse<Filters> filters() {
        var jobs = openings.reportJobs();
        if (jobs.isEmpty()) return ApiResponse.ok(new Filters(jobs,List.of(),List.of()));
        return ApiResponse.ok(new Filters(jobs,mapper.companies(jobs.stream().map(ReportJob::company).distinct().toList()),
                mapper.departments(jobs.stream().map(ReportJob::department).distinct().toList())));
    }

    private List<ReportJob> scope(ReportDTO q) {
        if (!staff.has("report:query") || q.start().isAfter(q.end()) || q.start().getYear()<1 || q.end().getYear()>9999)
            return List.of();
        var ids = new HashSet<>(q.openings());
        var jobs = openings.reportJobs().stream().filter(j -> ids.contains(j.id()) && j.company().equals(q.company())
                && (q.department()==null || j.department().equals(q.department()))).toList();
        return jobs.size()==q.openings().size() ? jobs : List.of();
    }

    private static Long days(LocalDate from,LocalDate to) {
        return to==null || to.isBefore(from) ? null : ChronoUnit.DAYS.between(from,to);
    }

    private static boolean within(ReportDTO q, LocalDate date) {
        return date!=null && !date.isBefore(q.start()) && !date.isAfter(q.end());
    }

    private static Double average(List<Long> values) {
        var avg=values.stream().filter(Objects::nonNull).mapToLong(Long::longValue).average();
        return avg.isPresent() ? avg.getAsDouble() : null;
    }

    private static class Bucket {
        final Set<Long> ids = new HashSet<>();
        long visits,seconds,net,ongoing;
        void add(Visit v) {
            ids.add(v.application());
            visits++;
            seconds+=v.seconds();
            net+=v.net();
            if (v.ongoing()) ongoing++;
        }
        Stage stage(String name) { return new Stage(name,ids.size(),visits,seconds,net,ongoing); }
    }

    private Summary calculate(ReportDTO q,Instant cutoff) {
        var facts=mapper.facts(q,cutoff,false);
        var stages=new LinkedHashMap<String,Bucket>();
        for (String metric:List.of("SCREENING","INTERVIEW","WAIT_RESPONSE","PENDING_ARRIVAL"))
            stages.put(metric,new Bucket());
        for (var v:mapper.visits(q,cutoff,false)) stages.computeIfAbsent(v.metric(),k -> new Bucket()).add(v);
        long interviews=stages.getOrDefault("INTERVIEW",new Bucket()).ids.size();
        var seats=mapper.fills(q,cutoff,false);
        var filled=seats.stream().filter(f -> within(q,f.accepted())).toList();
        var referred=facts.stream().filter(f -> "REFERRED".equals(f.referral())).toList();
        var accepted=facts.stream().filter(f -> f.accepted()!=null).toList();
        return new Summary(facts.stream().map(Fact::candidate).distinct().count(),facts.size(),interviews,
                facts.isEmpty()?null:100.0*interviews/facts.size(),accepted.size(),referred.size(),
                facts.stream().filter(f -> "DISPUTED".equals(f.referral())).count(),
                referred.stream().filter(f -> f.accepted()!=null).count(),
                referred.stream().filter(f -> "ARRIVED".equals(f.stage())).count(),filled.size(),
                seats.stream().filter(f -> within(q,f.arrived())).count(),
                average(accepted.stream().map(f -> days(f.applied(),f.accepted())).toList()),
                stages.entrySet().stream().map(e -> e.getValue().stage(e.getKey())).toList(),mapper.work(q,cutoff));
    }

    public ApiResponse<Report> report(ReportDTO q, boolean publish) {
        var jobs=scope(q);
        if (jobs.isEmpty()) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        var actor=staff.currentStaffId();
        var key=jobs.stream().map(ReportJob::id).sorted().toList().toString();
        var cutoff=mapper.cutoff();
        var result=calculate(q,cutoff);
        try {
            if (publish) mapper.publish(q,actor,key,cutoff,JSON.writeValueAsString(result));
            var versions=new ArrayList<Version>();
            for (var v:mapper.history(q,actor,key))
                versions.add(new Version(v.id(),v.cutoff(),v.rule(),JSON.readValue(v.result(),Summary.class)));
            return ApiResponse.ok(new Report(cutoff,1,result,versions,jobs.stream().allMatch(ReportJob::detail)));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("统计快照格式异常",error);
        }
    }

    public ApiResponse<Detail> detail(ReportDTO q) {
        var jobs=scope(q);
        if (jobs.isEmpty() || !jobs.stream().allMatch(ReportJob::detail))
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        var cutoff=mapper.cutoff();
        var visits=new HashMap<Long,List<Visit>>();
        for (var v:mapper.visits(q,cutoff,true)) visits.computeIfAbsent(v.application(),k -> new ArrayList<>()).add(v);
        var lines=mapper.facts(q,cutoff,true).stream().map(f -> new Line(f.id(),f.opening(),f.applied(),f.stage(),
                f.referral(),f.source(),f.accepted(),f.terminal(),days(f.applied(),f.accepted()!=null?f.accepted():f.terminal()),
                visits.getOrDefault(f.id(),List.of()))).toList();
        var fills=mapper.fills(q,cutoff,true).stream().map(f -> new Cycle(f.application(),f.opening(),f.seat(),f.opened(),
                f.accepted(),days(f.opened(),f.accepted()),f.arrived(),f.verified(),f.released())).toList();
        return ApiResponse.ok(new Detail(lines,fills));
    }
}
