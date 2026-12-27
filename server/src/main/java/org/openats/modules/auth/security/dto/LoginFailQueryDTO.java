package org.openats.modules.auth.security.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Set;
import lombok.Data;
import org.openats.common.model.PageQueryDTO;

/**
 * 登录失败 分页查询表单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Data
public class LoginFailQueryDTO extends PageQueryDTO {

    private static final Set<String> SORTABLE_COLUMNS = columnsOf("t_login_fail",
            "login_fail_id", "user_id", "user_type", "login_name", "login_fail_count",
            "lock_flag", "login_lock_begin_time", "create_time", "update_time");

    @Override
    public Set<String> sortableColumns() {
        return SORTABLE_COLUMNS;
    }

    @Schema(description = "登录名")
    private String loginName;

    @Schema(description = "锁定状态")
    private Boolean lockFlag;

    @Schema(description = "登录失败锁定时间")
    private LocalDate loginLockBeginTimeBegin;

    @Schema(description = "登录失败锁定时间")
    private LocalDate loginLockBeginTimeEnd;

}
