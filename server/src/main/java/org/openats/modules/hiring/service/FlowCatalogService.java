package org.openats.modules.hiring.service;

import lombok.RequiredArgsConstructor;
import org.openats.modules.application.api.FlowLookup;
import org.openats.modules.opening.api.FlowCatalog;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FlowCatalogService implements FlowCatalog {
    private final FlowLookup lookup;

    @Override
    public Revision revision(Long company, Long id) {
        var row = lookup.revision(company, id);
        return row == null ? null : new Revision(row.id(), row.number(), row.name(), row.published());
    }

    @Override
    public java.util.Map<Long, Revision> revisions(Long company, java.util.List<Long> ids) {
        var result = new java.util.HashMap<Long, Revision>();
        lookup.revisions(company, ids).forEach((id, row) ->
                result.put(id, new Revision(id, row.number(), row.name(), row.published())));
        return result;
    }
}
