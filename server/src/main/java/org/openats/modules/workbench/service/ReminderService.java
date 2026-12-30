package org.openats.modules.workbench.service;

import java.time.Instant;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.notification.api.WorkMessages;
import org.openats.modules.notification.api.WorkMessages.Reminder;
import org.openats.modules.workbench.dto.WorkReminderDTO;
import org.openats.modules.workbench.mapper.ReminderMapper;
import org.openats.modules.workbench.mapper.WorkbenchMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class ReminderService {
    private static final ZoneId COMPANY_ZONE = ZoneId.of("Asia/Shanghai");
    private final PlatformTransactionManager transactions;
    private final CurrentStaff staff;
    private final WorkbenchService workbench;
    private final WorkbenchMapper mapper;
    private final ReminderMapper reminders;
    private final WorkMessages messages;

    @Transactional
    public ApiResponse<String> remind(WorkReminderDTO input) {
        var row = workbench.managedItem(input.companyId(),input.itemKey(),input.ownerId());
        if (row==null) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        boolean accepted = messages.enqueue(new Reminder(row.companyId(),row.itemKey(),row.ownerId(),null,
                staff.currentStaffId(),input.request().toString()));
        return accepted ? ApiResponse.ok() : ApiResponse.userErrorParam("请求号已用于其他催办");
    }

    @Scheduled(initialDelay=60000, fixedDelay=60000)
    public void scan() { scan(Instant.now()); }

    public void scan(Instant now) {
        var day = now.atZone(COMPANY_ZONE).toLocalDate();
        var tx = new TransactionTemplate(transactions);
        for (Long company : reminders.dueCompanies(now)) {
            tx.executeWithoutResult(status -> {
                if (mapper.lockCompany(company)==null) return;
                for (Long owner : reminders.owners(company)) {
                    for (var item : workbench.items(owner,company,false)) {
                        if (item.canAct() && item.dueAt()!=null && !item.dueAt().isAfter(now)) {
                            messages.enqueue(new Reminder(company,item.itemKey(),owner,day,null,null));
                        }
                    }
                }
            });
        }
    }
}
