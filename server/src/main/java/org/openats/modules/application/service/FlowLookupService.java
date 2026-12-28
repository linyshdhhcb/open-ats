package org.openats.modules.application.service;

import lombok.RequiredArgsConstructor;
import org.openats.modules.application.api.FlowLookup;
import org.openats.modules.application.mapper.FlowMapper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FlowLookupService implements FlowLookup {
    private final FlowMapper mapper;

    @Override
    public Revision revision(Long company, Long id) {
        var row = mapper.summary(company, id);
        return row == null ? null : new Revision(row.getFlowRevisionId(), row.getFlowVersion(),
                row.getName(), "PUBLISHED".equals(row.getStatus()));
    }

    @Override
    public java.util.Map<Long, Revision> revisions(Long company, java.util.List<Long> ids) {
        if (ids.isEmpty()) return java.util.Map.of();
        var result = new java.util.HashMap<Long, Revision>();
        for (var row : mapper.summaries(company, ids)) {
            result.put(row.getFlowRevisionId(), new Revision(row.getFlowRevisionId(), row.getFlowVersion(),
                    row.getName(), "PUBLISHED".equals(row.getStatus())));
        }
        return result;
    }
}
