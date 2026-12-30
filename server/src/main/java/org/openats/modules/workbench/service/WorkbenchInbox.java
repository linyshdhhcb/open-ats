package org.openats.modules.workbench.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.modules.notification.api.WorkInbox;
import org.openats.modules.workbench.vo.WorkItem;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkbenchInbox implements WorkInbox {
    private final WorkbenchService workbench;

    public List<String> visibleKeys(Long employeeId) {
        return workbench.items(employeeId,null,false).stream().filter(WorkItem::canAct)
                .map(item -> item.companyId()+":"+item.itemKey()).toList();
    }
}
