package org.openats.modules.system.health.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Set;
import lombok.Data;
import org.openats.common.model.PageQueryDTO;

/**
 * 心跳记录 查询
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class HeartbeatRecordQueryDTO extends PageQueryDTO {

    private static final Set<String> SORTABLE_COLUMNS = columnsOf("t_heart_beat_record",
            "heart_beat_record_id", "project_path", "server_ip", "process_no", "process_start_time",
            "heart_beat_time");

    @Override
    public Set<String> sortableColumns() {
        return SORTABLE_COLUMNS;
    }

    @Schema(description = "关键字")
    private String keywords;

    @Schema(description = "开始日期")
    private LocalDate startDate;

    @Schema(description = "结束日期")
    private LocalDate endDate;

}
