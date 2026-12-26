package org.openats.modules.system.config.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 配置更新表单
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class ConfigUpdateDTO extends ConfigCreateDTO {

    @Schema(description = "configId")
    @NotNull(message = "configId不能为空")
    private Long configId;
}
