package org.openats.modules.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;
import org.openats.modules.application.api.Questionnaires.Snapshot;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.IntakeDTO.*;
import org.openats.modules.application.dto.RegisterDTO;
import org.openats.modules.application.dto.ResumeUploadDTO;
import org.openats.modules.application.entity.*;
import org.openats.modules.application.mapper.IntakeMapper;
import org.openats.modules.application.mapper.PortalMapper;
import org.openats.modules.candidate.api.CandidateMaterials;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.PublicOpenings;
import org.openats.modules.opening.api.PublicOpenings.Intake;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class IntakeService {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final PublicOpenings publications;
    private final PortalMapper portal;
    private final IntakeMapper mapper;
    private final CandidateMaterials materials;
    private final ApplicationService applications;
    private final CurrentStaff staff;
    private final ApplicationAccess access;
    private final FormService forms;
    private final GuestService guests;

    public record State(Long revision, Long publicationId, PublicOpenings.Form form, Answers answers,
                        String filename, String status, String receipt, Snapshot questionnaire,
                        JsonNode formAnswers, boolean formChanged, Snapshot previousForm, JsonNode previousAnswers) {}
    public record Pending(Long accessId, String name, String email, String status, String submittedAt) {}

    private static <T> ApiResponse<T> error(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static Answers read(IntakeEntity row) {
        try {
            return JSON.readValue(row.getAnswers(), Answers.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("申请表无法读取", ex);
        }
    }

    private PortalAccessEntity verified(String session) {
        return session.isBlank() ? null : portal.bySession(PortalService.digest(session));
    }

    private PortalAccessEntity intakeAccess(String session) {
        return GuestService.guest(session) ? guests.access(session) : verified(session);
    }

    public ApiResponse<State> guestReceipt(String session) {
        var user=guests.access(session);
        if (user==null) return denied();
        var row=mapper.find(user.getAccessId());
        return row!=null && row.getSubmittedAt()!=null ? receipt(row,true) : denied();
    }

    public ApiResponse<State> state(String session) {
        var user = intakeAccess(session);
        if (user == null) return denied();
        var row = mapper.find(user.getAccessId());
        if (row != null && row.getSubmittedAt() != null) return receipt(row,GuestService.guest(session));
        if (user.getPublicationId() == null) return ApiResponse.ok(null);
        var job = publications.intake(user.getCompanyId(), user.getPublicationId(), false);
        if (job == null) {
            if (GuestService.guest(session) && row!=null) {
                var original = forms.application(user.getCompanyId(),row.getFormRevisionId());
                return ApiResponse.ok(new State(row.getRevision(),row.getPublicationId(),null,read(row),null,
                        "CLOSED",null,original,forms.read(row.getFormAnswers()),false,null,null));
            }
            return error("职位当前未开放收件");
        }
        return draft(user, job, row);
    }

    private ApiResponse<State> draft(PortalAccessEntity user, Intake job, IntakeEntity row) {
        String file = row == null ? null : materials.portalFile(user.getAccessId(), row.getAssetId(), false);
        var publication = mapper.publication(user.getCompanyId(),user.getPublicationId(),false);
        if (publication==null) return error("职位当前未开放收件");
        Snapshot form = forms.application(user.getCompanyId(),publication.formRevisionId());
        boolean changed = row!=null && !Objects.equals(row.getFormRevisionId(),publication.formRevisionId());
        Snapshot previous = changed ? forms.application(user.getCompanyId(),row.getFormRevisionId()) : null;
        var answers = forms.read(row==null ? null : row.getFormAnswers());
        var current = form==null ? null : FormRules.project(form.definition(),answers,false,false);
        return ApiResponse.ok(new State(row == null ? 0L : row.getRevision(), user.getPublicationId(), job.form(),
                row == null ? null : read(row), file, "DRAFT", null,form,current,changed,previous,changed ? answers : null));
    }

    private ApiResponse<State> receipt(IntakeEntity row, boolean guest) {
        return ApiResponse.ok(new State(row.getRevision(), row.getPublicationId(), null, null, null,
                guest ? ("ACCEPTED".equals(row.getStatus()) ? "ACCEPTED" : "RECEIVED") : row.getStatus(), "WEB-" + row.getAccessId(),null,null,false,null,null));
    }

    public ApiResponse<Void> supplement(String session, Supplement input) {
        var user = verified(session);
        if (user == null || user.getApplicationId() == null) return denied();
        String body = blank(input.resumeText()) ? null : input.resumeText().strip();
        if (body == null && input.assetId() == null) return error("请提交正文或 PDF");
        String digest = ApplicationService.digest(body, input.assetId());
        Long application = user.getApplicationId();
        Long company = user.getCompanyId();
        var prior = mapper.supplementDigest(application, input.requestId().toString());
        if (prior != null) return prior.equals(digest) ? ApiResponse.ok() : error("请求内容已变化");
        var subject = mapper.activeSubject(company, application);
        if (subject == null) return error("该应聘已结束");
        var original = materials.snapshots(company, List.of(subject.resumeId()), true).get(subject.resumeId());
        if (original == null) return denied();
        if (input.assetId() != null && materials.portalFile(user.getAccessId(), input.assetId(), true) == null)
            return error("请重新上传本次应聘的原件");
        var saved = materials.append(company, null, subject.candidateId(), new CandidateMaterials.Submission(
                original.name(), original.phone(), user.getEmail(), body, "MARKDOWN", input.assetId(), user.getAccessId()));
        if (saved == null) throw new IllegalStateException("材料版本写入失败");
        mapper.rememberSupplement(company, application, subject.candidateId(), saved.resumeId(), input.requestId().toString(), digest);
        return ApiResponse.ok();
    }

    public ApiResponse<Map<String,String>> upload(String session, File file) {
        var user = intakeAccess(session);
        if (GuestService.guest(session) && user!=null && user.getApplicationId()!=null) return denied();
        if (user == null) return denied();
        if (user.getApplicationId() != null) {
            var subject = mapper.activeSubject(user.getCompanyId(), user.getApplicationId());
            return subject == null ? denied() : uploadPdf(user, file, subject.openingId());
        }
        var row = mapper.find(user.getAccessId());
        if (row != null && row.getSubmittedAt() != null) return denied();
        var job = publications.intake(user.getCompanyId(), user.getPublicationId(), true);
        if (job == null) return error("职位当前未开放收件");
        var result = uploadPdf(user, file, job.openingId());
        if (GuestService.guest(session) && result.getOk()) guests.asset(user.getAccessId(), result.getData().get("assetId"));
        return result;
    }

    private ApiResponse<Map<String,String>> uploadPdf(PortalAccessEntity user, File file, Long opening) {
        var input = new ResumeUploadDTO();
        input.setOpeningId(opening);
        input.setName(file.name());
        input.setPdf(file.pdf());
        return applications.stagePdf(input, user.getCompanyId(), null, null, user.getAccessId());
    }

    // Serialize retries on the verified access row. Recheck opening and publication before accepting any edit.
    public ApiResponse<State> write(String session, Save input, boolean submit) {
        boolean guest=GuestService.guest(session);
        if (guest && input.requestId()==null) return error("请核对申请资料");
        var user = intakeAccess(session);
        if (user == null) return denied();
        var row = mapper.find(user.getAccessId());
        String json;
        try {
            json = JSON.writeValueAsString(input.answers());
        } catch (JsonProcessingException ex) {
            return error("请核对申请资料");
        }
        String digest = ApplicationService.digest(input.publicationId(), input.revision(), input.confirmVersion(),
                input.intentConfirmed(), json);
        boolean versioned = input.formRevisionId()!=null || input.formAnswers()!=null || input.noticeVersion()!=null;
        if (versioned && input.requestId()==null) return error("请核对申请资料");
        if (input.requestId()!=null) {
            if (input.formAnswers()!=null && (!input.formAnswers().isObject() || input.formAnswers().size()>40
                    || input.formAnswers().toString().length()>180000)) return error("请核对申请资料");
            digest = ApplicationService.digest(digest,submit,input.requestId(),input.formRevisionId(),input.noticeVersion(),
                    input.formAnswers()==null ? null : FormRules.canonical(input.formAnswers()).toString());
        }
        if (row != null && row.getSubmittedAt() != null)
            return submit && digest.equals(row.getDigest()) ? receipt(row,guest) : error("申请已提交，请刷新查看回执");
        ObjectNode requests = (ObjectNode) forms.read(row==null ? null : row.getFormRequests());
        boolean replay = input.requestId()!=null && requests.has(input.requestId());
        if (replay && !digest.equals(requests.path(input.requestId()).asText())) return error("请求内容已变化");
        if (user.getPublicationId() == null) return denied();
        if (!input.publicationId().equals(user.getPublicationId())
                || row!=null && !input.publicationId().equals(row.getPublicationId())) return denied();
        var job = publications.intake(user.getCompanyId(), user.getPublicationId(), true);
        if (job == null) return error("职位当前未开放收件");
        var form = job.form();
        if (!input.publicationId().equals(form.publicationId())) return denied();
        if (replay && row.getRevision()==input.revision()+1) return draft(user,job,row);
        if (input.revision() != (row == null ? 0L : row.getRevision())) return error("草稿已更新，请重新载入");
        var publication = mapper.publication(user.getCompanyId(),input.publicationId(),true);
        if (publication==null) return error("职位当前未开放收件");
        Snapshot current = forms.application(user.getCompanyId(),publication.formRevisionId());
        boolean changed = row!=null && !Objects.equals(row.getFormRevisionId(),publication.formRevisionId());
        if (changed && !input.confirmVersion() || !Objects.equals(input.noticeVersion(),current==null ? null : current.revision()))
            return error("表单已换版，请重新载入并确认新版");
        String extras;
        try {
            extras = forms.answers("APPLICATION",current,input.formRevisionId(),input.formAnswers(),submit);
        } catch (IllegalArgumentException invalid) {
            return error(invalid.getMessage());
        }
        var data = input.answers();
        for (String key : List.of("EDUCATION","EXPERIENCE","PORTFOLIO")) {
            boolean shown = form.requiredFields().contains(key);
            if (shown && submit && blank(data.field(key))) return error("请补齐岗位必填项");
            if (!shown && data.field(key) != null) return error("申请字段与岗位不符");
        }
        if (submit && (!input.intentConfirmed() || blank(data.name()))) return error("请填写姓名并确认应聘意向");
        if (submit && !form.resumeOptional() && data.assetId() == null && blank(data.resumeText()))
            return error("请提供简历正文或 PDF");
        var flow = submit ? applications.publicFlow(user.getCompanyId(), job.flowRevisionId()) : null;
        if (submit && flow == null) return error("职位当前未开放收件");
        if (data.assetId() != null && materials.portalFile(user.getAccessId(), data.assetId(), submit) == null)
            return error("原件已过期或不可用，请重新上传");
        if (guest && !submit && row!=null && !changed && read(row).equals(data)
                && forms.read(extras).equals(forms.read(row.getFormAnswers()))) return draft(user,job,row);
        var previous = row;
        row = new IntakeEntity();
        row.setOriginalFormRevisionId(previous==null ? input.formRevisionId() : previous.getOriginalFormRevisionId());
        row.setFormRevisionId(input.formRevisionId());
        row.setNoticeVersion(submit ? input.noticeVersion() : null);
        row.setFormAnswers(extras);
        ObjectNode archived = (ObjectNode) forms.read(previous==null ? null : previous.getPriorFormAnswers());
        if (previous!=null && previous.getFormRevisionId()!=null) {
            var old = forms.read(previous.getFormAnswers());
            var kept = forms.read(extras);
            if (!old.isEmpty()) {
                var archivedValues = JSON.createObjectNode();
                old.fields().forEachRemaining(entry -> {
                    if (changed || !kept.has(entry.getKey())) archivedValues.set(entry.getKey(),entry.getValue());
                });
                if (!archivedValues.isEmpty()) archived.set(previous.getFormRevisionId()+"-"+previous.getRevision(),archivedValues);
            }
        }
        row.setPriorFormAnswers(archived.toString());
        if (input.requestId()!=null) requests.put(input.requestId(),digest);
        row.setFormRequests(requests.toString());
        row.setAccessId(user.getAccessId());
        row.setCompanyId(user.getCompanyId());
        row.setOpeningId(job.openingId());
        row.setPublicationId(form.publicationId());
        row.setRevision(input.revision()+1);
        row.setAnswers(json);
        row.setAssetId(data.assetId());
        row.setStatus("DRAFT");
        row.setEmail(user.getEmail());
        if (submit) {
            row.setDigest(digest);
            row.setSubmittedAt(Instant.now());
            row.setStatus(duplicate(row) ? "REVIEW" : job.assignmentId() == null ? "UNASSIGNED" : "ACCEPTED");
        }
        if (mapper.save(row)!=1) throw new IllegalStateException("草稿已变化");
        if (guest && !submit) guests.renew(row.getAccessId());
        else if (mapper.renew(row) != 1) throw new IllegalStateException("草稿已变化");
        user.setPublicationId(form.publicationId());
        if (!submit) return draft(user, job, row);
        if ("ACCEPTED".equals(row.getStatus())) accept(row, job, flow);
        return receipt(row,guest);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private boolean duplicate(IntakeEntity row) {
        Long company = row.getCompanyId();
        Long opening = row.getOpeningId();
        if (mapper.existing(company, opening, row.getEmail())) return true;
        var ids = materials.matchingResumes(company, row.getEmail());
        return !ids.isEmpty() && mapper.unlinked(company, opening, ids);
    }

    private void accept(IntakeEntity row, Intake job, FlowEntity flow) {
        var data = read(row);
        var input = new RegisterDTO();
        input.setOpeningId(row.getOpeningId());
        input.setName(data.name());
        input.setPhone(data.phone());
        input.setEmail(row.getEmail());
        input.setResumeText(data.resumeText());
        input.setBodyFormat("MARKDOWN");
        input.setAssetId(row.getAssetId());
        input.setSourceCode("CAREERS");
        input.setAppliedAt(row.getSubmittedAt());
        input.setAppliedDate(row.getSubmittedAt().atZone(ZoneId.of("Asia/Shanghai")).toLocalDate());
        input.setPrecision("INSTANT");
        input.setEvidenceRef("官网 WEB-" + row.getAccessId());
        input.setIntentConfirmed(true);
        var key = new RegistrationEntity();
        key.setCompanyId(row.getCompanyId());
        key.setAssignmentId(job.assignmentId());
        key.setReceivedBy(job.ownerId());
        key.setPortalAccessId(row.getAccessId());
        key.setFlowVersion(flow.getFlowVersion());
        key.setStage(new BoardDefinition(flow).first());
        key.setVersion(1L);
        applications.persist(input, key, null, false);
        if (key.getApplicationId() == null || mapper.convert(row.getAccessId(), key.getApplicationId()) != 1)
            throw new IllegalStateException("受理未完成");
    }

    private ApplicationAccess.Scope scope(Long opening) {
        var scope = access.applicationScope(opening, ApplicationAccess.Operation.REGISTER);
        return scope != null && !scope.restricted() && scope.contact() && staff.has("application:query") ? scope : null;
    }

    public ApiResponse<List<Pending>> queue(Long opening) {
        var scope = scope(opening);
        if (scope == null) return denied();
        return ApiResponse.ok(mapper.pending(scope.companyId(), opening).stream()
                .map(r -> new Pending(r.getAccessId(), read(r).name(), r.getEmail(), r.getStatus(),
                        r.getSubmittedAt().toString())).toList());
    }

    public ApiResponse<Void> resolve(Decision decision) {
        var scope = scope(decision.openingId());
        if (scope == null) return denied();
        var row = mapper.lockPending(scope.companyId(), decision.openingId(), decision.accessId());
        if (row == null) return denied();
        if (decision.accept()) {
            var job = publications.intake(scope.companyId(), row.getPublicationId(), true);
            if (job == null || job.assignmentId() == null) return error("请先恢复职位收件与经办分工");
            var flow = applications.publicFlow(row.getCompanyId(), job.flowRevisionId());
            if (flow == null) return error("职位当前未开放收件");
            accept(row, job, flow);
        } else if (!"REVIEW".equals(row.getStatus())) return denied();
        if (mapper.decide(row.getAccessId(), scope.actorId(), decision.accept() ? "ACCEPTED" : "DUPLICATE") != 1)
            throw new IllegalStateException("核实状态已变化");
        return ApiResponse.ok();
    }
}
