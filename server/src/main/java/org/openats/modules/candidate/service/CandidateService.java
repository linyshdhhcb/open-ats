package org.openats.modules.candidate.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.modules.candidate.api.CandidateMaterials;
import org.openats.modules.candidate.entity.ResumeEntity;
import org.openats.modules.candidate.mapper.CandidateMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class CandidateService implements CandidateMaterials {
    private final CandidateMapper mapper;

    @Override
    public Saved append(Long company, Long actor, Long candidate, Submission input) {
        var row = new ResumeEntity();
        if (candidate == null) {
            if (mapper.insertCandidate(company, actor, input, row) != 1) throw new IllegalStateException("建档失败");
        } else {
            if (!input.name().equals(mapper.lockName(company, candidate))) return null;
            row.setCandidateId(candidate);
        }
        if (mapper.insertResume(company, actor, input, row) != 1) throw new IllegalStateException("保存简历失败");
        return new Saved(row.getCandidateId(), row.getResumeId());
    }

    @Override
    public Map<Long, Snapshot> snapshots(Long company, List<Long> resumeIds, boolean contact) {
        if (resumeIds.isEmpty()) return Map.of();
        return mapper.snapshots(company, resumeIds, contact).stream().collect(Collectors.toMap(
                ResumeEntity::getResumeId, r -> new Snapshot(r.getName(), r.getResumeVersion(),
                        r.getPhone(), r.getEmail(), r.getResumeText())));
    }
}
