package org.openats.modules.offer.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.offer.dto.OfferConfigDTO;
import org.openats.modules.offer.dto.OfferPayDTO;
import org.openats.modules.offer.entity.OfferEntity;
import org.openats.modules.offer.mapper.OfferMapper;
import org.openats.modules.recruiting.api.ConfigurationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfferCatalog {
    private final OfferMapper mapper;
    private final CurrentStaff identity;
    private final ConfigurationAccess access;
    private final OpeningAccess recruiting;
    private static final ObjectMapper json = new ObjectMapper();

    public record Line(String code, int revision, String label, String amount, boolean visible) {}
    public record Snapshot(String templateCode, Integer templateRevision, String body, int validDays, List<Line> items) {}
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Version(long contentVersion, long applicationVersion, String amount, String currency,
                          String period, String agreedDate, Snapshot snapshot) {}

    @Transactional(readOnly=true)
    public ApiResponse<List<OfferConfigDTO>> catalog(Long company, boolean admin) {
        if (admin) {
            if (access.configurationGrant(company, "TEMPLATE_QUERY") == null) return denied();
        } else if (recruiting.grants(company, identity.currentStaffId()).stream().noneMatch(g ->
                g.actions().containsAll(List.of("OFFER_CREATE","SALARY_WRITE")))) return denied();
        return ApiResponse.ok(mapper.catalog(company).stream().filter(c -> admin || c.enabled()).toList());
    }

    @Transactional
    public ApiResponse<Integer> publish(OfferConfigDTO c) {
        var grant = access.lockConfigurationGrant(c.companyId(), "TEMPLATE_SAVE");
        if (grant == null) return denied();
        boolean template = "TEMPLATE".equals(c.kind());
        if (template ? !validBody(c.body()) || c.period()!=null || c.required() || c.visible()
                     : c.period()==null || c.body()!=null) return invalid();
        var prior = mapper.catalog(c.companyId()).stream()
                .filter(p -> p.kind().equals(c.kind()) && p.code().equals(c.code())).findFirst();
        if (prior.map(OfferConfigDTO::revision).orElse(0).intValue()!=c.revision()
                || (!c.enabled() && prior.isEmpty())) return invalid();
        if (mapper.publish(c,grant,identity.currentStaffId())!=1) return invalid();
        return ApiResponse.ok(c.revision()+1);
    }

    private static boolean validBody(String body) {
        if (body==null || body.isBlank()) return false;
        String plain = body.replace("{title}", "").replace("{department}", "").replace("{location}", "");
        return !plain.contains("{") && !plain.contains("}");
    }

    // Only server-resolved, non-salary fields may enter the candidate-facing body.
    public boolean prepare(OfferEntity row, OfferPayDTO input) {
        if (input.getValidDays()==null || (input.getTemplateCode()==null)!=(input.getTemplateRevision()==null)) return false;
        var items = new TreeMap<String, OfferPayDTO.Item>();
        for (var item : input.getItems()) if (items.put(item.code(), item)!=null) return false;
        String body = null;
        List<Line> lines = new ArrayList<>();
        for (var c : mapper.catalog(row.getCompanyId())) {
            if (!c.enabled()) continue;
            if ("TEMPLATE".equals(c.kind())) {
                if (c.code().equals(input.getTemplateCode()) && c.revision().equals(input.getTemplateRevision())) {
                    var values = Map.of("{title}",row.getTitle(),"{department}",row.getDepartmentName(),"{location}",row.getLocation());
                    body = java.util.regex.Pattern.compile("[{](title|department|location)[}]").matcher(c.body())
                            .replaceAll(m -> java.util.regex.Matcher.quoteReplacement(values.get(m.group())));
                }
                continue;
            }
            var item = items.remove(c.code());
            if (item==null) {
                if (c.required() && c.period().equals(row.getPeriod())) return false;
                continue;
            }
            if (!c.revision().equals(item.revision()) || !c.period().equals(item.period())
                    || !item.period().equals(row.getPeriod()) || !item.currency().equals(row.getCurrency())) return false;
            var amount = new BigDecimal(item.amount());
            if (amount.signum()<=0) return false;
            lines.add(new Line(c.code(),c.revision(),c.label(),amount.setScale(2).toPlainString(),c.visible()));
        }
        if (!items.isEmpty() || (input.getTemplateCode()!=null && body==null)) return false;
        try {
            row.setTermsSnapshot(json.writeValueAsString(new Snapshot(input.getTemplateCode(),
                    input.getTemplateRevision(),body,input.getValidDays(),lines)));
            return true;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Offer snapshot",e);
        }
    }

    public Snapshot snapshot(OfferEntity row) {
        if (row.getTermsSnapshot()==null) return null;
        try {
            return json.readValue(row.getTermsSnapshot(),Snapshot.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Offer snapshot");
        }
    }

    public boolean same(OfferEntity row, OfferPayDTO input) {
        var s = snapshot(row);
        if (s==null) return input.getItems().isEmpty() && input.getTemplateCode()==null
                && input.getTemplateRevision()==null && Objects.equals(input.getValidDays(),7);
        if (!Objects.equals(s.templateCode(),input.getTemplateCode()) || !Objects.equals(s.templateRevision(),input.getTemplateRevision())
                || !Objects.equals(s.validDays(),input.getValidDays()) || s.items().size()!=input.getItems().size()) return false;
        return s.items().stream().allMatch(line -> input.getItems().stream().anyMatch(i ->
                i.code().equals(line.code()) && i.revision()==line.revision() && i.period().equals(row.getPeriod())
                && i.currency().equals(row.getCurrency()) && new BigDecimal(i.amount()).compareTo(new BigDecimal(line.amount()))==0));
    }

    public List<Version> history(Long id, boolean salary) {
        return mapper.history(id).stream().map(r -> new Version(r.getContentVersion(),r.getApplicationVersion(),
                salary ? r.getAmount().toPlainString() : null, salary ? r.getCurrency() : null,
                salary ? r.getPeriod() : null, Objects.toString(r.getAgreedDate(),null),
                salary ? snapshot(r) : null)).toList();
    }

    private static <T> ApiResponse<T> denied() { return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION); }
    private static <T> ApiResponse<T> invalid() { return ApiResponse.userErrorParam("请核对配置版本及模板变量"); }
}
