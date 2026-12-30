package org.openats.modules.offer.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.offer.dto.HandoffDTO;
import org.openats.modules.offer.dto.OfferConfirmArrivalDTO;
import org.openats.modules.offer.mapper.OfferMapper;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HandoffService {
    private static final String HEADER="offerId,version,plannedDate,actualDate";
    private final CurrentStaff identity;
    private final OfferMapper mapper;
    private final OfferService offers;
    private final JoiningService joining;
    private final OpeningAccess access;
    private final OfferActionService actions;
    private record Line(long offer,long version,LocalDate date) {}
    private record Ticket(Long actor,Long company,String digest,Instant until,Map<Integer,Line> accepted) {}
    public record Preview(String token,List<Integer> accepted,List<Integer> rejected) {}
    private final Map<String,Ticket> tickets=Collections.synchronizedMap(new LinkedHashMap<>());

    @Transactional
    public ApiResponse<?> handle(HandoffDTO input) {
        var actor=identity.currentStaffId();
        if (actor==null || !identity.has("offer:detail")) return denied();
        String op=input.operation();
        if ("PREVIEW".equals(op)) return preview(input,actor);
        if ("IMPORT".equals(op)) return confirm(input,actor);
        if (input.offerId()==null || input.version()==null || input.evidence()==null || input.evidence().isBlank()) return denied();
        var ref=mapper.find(input.offerId());
        if (ref==null || !input.companyId().equals(ref.getCompanyId())) return denied();
        var row=joining.lock(ref,actor,input.version());
        if (row==null) return denied();
        String csv=null;
        if ("EXPORT".equals(op)) {
            var seat=access.grants(row.getCompanyId(),actor);
            if (seat.stream().noneMatch(g -> g.id().equals(row.getAssignmentId())
                    && g.permits(row.getDepartmentId(),"ONBOARD_EXPORT") && g.actions().contains("OFFER_ARRIVAL"))) return denied();
            csv=HEADER+"\r\n"+row.getOfferId()+","+row.getVersion()+","+Objects.toString(row.getPlannedDate(),"")+",\r\n";
        } else if ("RECEIVED".equals(op) && !List.of("EXPORT","MANUAL").contains(Objects.toString(row.getHandoff(),""))) return denied();
        String batch=UUID.randomUUID().toString();
        if (mapper.handoff(row,actor,batch,op,input.evidence(),csv==null?null:digest(csv))!=1)
            throw new IllegalStateException("交接写入失败");
        return ApiResponse.ok(csv==null?batch:csv);
    }

    private ApiResponse<?> preview(HandoffDTO input,Long actor) {
        if (input.csv()==null) return denied();
        var lines=input.csv().lines().toList();
        if (lines.size()<2 || lines.size()>101 || !HEADER.equals(lines.get(0))) return denied();
        Map<Integer,Line> accepted=new LinkedHashMap<>();
        List<Integer> rejected=new ArrayList<>();
        Set<Long> seen=new HashSet<>();
        for (int i=1;i<lines.size();i++) {
            String[] values=lines.get(i).split(",",-1);
            try {
                if (values.length==4) {
                    long id=Long.parseLong(values[0]),version=Long.parseLong(values[1]);
                    LocalDate date=LocalDate.parse(values[3]);
                    var ref=mapper.find(id);
                    if (ref!=null && input.companyId().equals(ref.getCompanyId()) && ref.getVersion()==version
                            && Objects.toString(ref.getPlannedDate(),"").equals(values[2])
                            && ref.getRespondedAt()!=null && !date.isBefore(ref.getRespondedAt().atZone(ZoneId.of("Asia/Shanghai")).toLocalDate())
                            && !date.isAfter(LocalDate.now(ZoneId.of("Asia/Shanghai")))) {
                        var view=offers.detail(id).getData();
                        if (view!=null && view.canConfirmArrival() && seen.add(id)) {
                            accepted.put(i+1,new Line(id,version,date));
                            continue;
                        }
                    }
                }
            } catch (NumberFormatException | DateTimeException ignored) { /* Report only the line number. */ }
            rejected.add(i+1);
        }
        String token=UUID.randomUUID().toString();
        synchronized(tickets) {
            tickets.values().removeIf(t -> !t.until().isAfter(Instant.now()));
            if (tickets.size()>=512) tickets.remove(tickets.keySet().iterator().next());
            tickets.put(token,new Ticket(actor,input.companyId(),digest(input.csv()),Instant.now().plusSeconds(600),Map.copyOf(accepted)));
        }
        return ApiResponse.ok(new Preview(token,List.copyOf(accepted.keySet()),rejected));
    }

    private ApiResponse<?> confirm(HandoffDTO input,Long actor) {
        Ticket ticket=tickets.get(input.token());
        if (ticket==null || input.line()==null || input.csv()==null || !actor.equals(ticket.actor())
                || !ticket.company().equals(input.companyId()) || !ticket.until().isAfter(Instant.now())
                || !ticket.digest().equals(digest(input.csv())) || input.evidence()==null || input.evidence().isBlank()) return denied();
        var line=ticket.accepted().get(input.line());
        if (line==null) return denied();
        String batch=input.token()+"-"+input.line();
        var ref=mapper.find(line.offer());
        if (ref==null || !ticket.company().equals(ref.getCompanyId())) return denied();
        var command=new OfferConfirmArrivalDTO();
        command.setActualDate(line.date().toString());
        command.setRequestId(batch);
        command.setEvidence(input.evidence());
        command.setOnboardingId(ref.getOnboardingId());
        command.setExpectedVersion(line.version());
        command.setOccupationId(ref.getOccupationId());
        command.setContentVersion(ref.getContentVersion());
        command.setOfferId(line.offer());
        var result=actions.execute(command);
        if (!Boolean.TRUE.equals(result.getOk())) return result;
        if (!mapper.imported(ref.getOnboardingId(),batch,actor)
                && mapper.handoff(ref,actor,batch,"IMPORT",input.evidence(),ticket.digest())!=1)
            throw new IllegalStateException("回填记录写入失败");
        return result;
    }

    private static String digest(String data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }

    private static ApiResponse<?> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
}
