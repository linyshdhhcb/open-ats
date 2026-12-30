package org.openats.modules.workbench.service;

import lombok.RequiredArgsConstructor;
import org.openats.modules.application.api.PauseClock;
import org.openats.modules.workbench.mapper.WorkbenchMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkClockService implements PauseClock {
    private final WorkbenchMapper mapper;

    @Override
    @Transactional(propagation=Propagation.MANDATORY)
    public void synchronize(Long company, Long visit, Long pause) {
        for (var row : mapper.clocks(company,visit,pause)) {
            if (row.calendarVersion()!=WorkingHours.VERSION) throw new IllegalStateException("工作日历版本不受支持");
            boolean freeze = row.endedAt()==null;
            var due = freeze ? row.dueAt() : WorkingHours.resume(row.dueAt(),row.startedAt(),row.endedAt(),row.remainingMs());
            Long remaining = freeze ? WorkingHours.remaining(row.startedAt(),row.dueAt()) : null;
            int updated = mapper.adjustClock(company,row.itemKey(),row.version(),due,
                    freeze ? row.startedAt() : null,remaining);
            if (updated!=1) throw new IllegalStateException("工作期限已变化");
        }
    }
}
