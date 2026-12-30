package org.openats.modules.notification.message.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Set;
import lombok.Data;
import org.hibernate.validator.constraints.Length;
import org.openats.common.annotation.CheckEnum;
import org.openats.common.annotation.SchemaEnum;
import org.openats.common.model.PageQueryDTO;
import org.openats.modules.notification.message.enums.MessageTypeEnum;

/**
 * 消息查询form
 *
 * 
 * @date 2024/06/22 20:20
 */
@Data
public class MessageQueryDTO extends PageQueryDTO {

    private static final Set<String> SORTABLE_COLUMNS = columnsOf("t_message",
            "message_id", "message_type", "receiver_user_type", "receiver_user_id", "data_id",
            "title", "content", "read_flag", "read_time", "create_time",
            "update_time");

    @Override
    public Set<String> sortableColumns() {
        return SORTABLE_COLUMNS;
    }

    @Schema(description = "搜索词")
    @Length(max = 50, message = "搜索词最多50字符")
    private String searchWord;

    @SchemaEnum(value = MessageTypeEnum.class)
    @CheckEnum(value = MessageTypeEnum.class, message = "消息类型")
    private Integer messageType;

    @Schema(description = "是否已读")
    private Boolean readFlag;

    @Schema(description = "查询开始时间")
    private LocalDate startDate;

    @Schema(description = "查询结束时间")
    private LocalDate endDate;

    @Schema(description = "接收人")
    private Long receiverUserId;

    @Schema(description = "接收人类型")
    private Integer receiverUserType;

    @com.fasterxml.jackson.annotation.JsonIgnore
    private boolean personal;
}
