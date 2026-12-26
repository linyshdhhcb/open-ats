package org.openats.modules.auth.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.openats.common.model.PageQueryDTO;

/**
 * 登录查询日志
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class LoginLogQueryDTO extends PageQueryDTO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户类型")
    private Integer userType;

    @Schema(description = "开始日期")
    private String startDate;

    @Schema(description = "结束日期")
    private String endDate;

    @Schema(description = "用户名称")
    private String userName;

    @Schema(description = "ip")
    private String ip;

}
