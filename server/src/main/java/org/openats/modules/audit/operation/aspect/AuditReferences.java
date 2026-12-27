package org.openats.modules.audit.operation.aspect;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openats.common.response.ApiResponse;
import org.openats.modules.audit.operation.entity.OperateLogEntity;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.HandlerMapping;

/** Only numeric references from typed commands and receipts. Never serialize a request or business object. */
final class AuditReferences {
    private static final List<String> KEYS = List.of("companyId", "assignmentId", "openingId", "applicationId",
            "interviewId", "participationId", "offerId", "occupationId", "responseId", "onboardingId",
            "expectedVersion", "contentVersion", "version");

    private AuditReferences() {}

    static void attach(OperateLogEntity entry, ServletRequestAttributes attributes, Object[] args, Object response) {
        var request = attributes.getRequest();
        String trace = UUID.randomUUID().toString();
        if (attributes.getResponse() != null) attributes.getResponse().setHeader("X-Audit-Id", trace);
        StringBuilder summary = new StringBuilder(entry.getContent()).append(" | traceId=").append(trace);
        Map<String, Long> refs = new LinkedHashMap<>();
        var pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern instanceof String path) {
            // Reconstruct detail URLs from bound IDs. Never retain malformed path values or matrix parameters.
            String route = path;
            if (args.length == 1 && args[0] instanceof Long id && path.endsWith("/detail/{id}")) {
                route = path.replace("{id}", id.toString());
                refs.put(path.substring(1, path.indexOf("/detail/")) + "Id", id);
            }
            entry.setUrl(route);
        }
        for (Object arg : args) collect(refs, arg);
        if (response instanceof ApiResponse<?> result && Boolean.TRUE.equals(result.getOk())) {
            collect(refs, result.getData());
        }
        refs.forEach((name, id) -> summary.append(' ').append(name).append('=').append(id));
        entry.setContent(summary.toString());
        entry.setUserAgent(null);
    }

    private static void collect(Map<String, Long> refs, Object value) {
        if (value == null || !value.getClass().getPackageName().startsWith("org.openats.modules.")) return;
        var bean = new BeanWrapperImpl(value);
        for (String name : KEYS) {
            if (bean.isReadableProperty(name) && bean.getPropertyValue(name) instanceof Long id) refs.put(name, id);
        }
    }
}
