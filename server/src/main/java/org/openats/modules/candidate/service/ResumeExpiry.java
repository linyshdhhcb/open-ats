package org.openats.modules.candidate.service;

import lombok.RequiredArgsConstructor;
import org.openats.modules.candidate.mapper.CandidateMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResumeExpiry {
    private final CandidateMapper mapper;

    @Scheduled(initialDelay = 60000, fixedDelay = 60000)
    public void expire() {
        mapper.expire();
    }
}
