package org.openats.common.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openats.common.enums.SystemEnvironmentEnum;

/**
 * 系统环境
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@AllArgsConstructor
@Getter
public class SystemEnvironment {

    /**
     * 是否位生产环境
     */
    private boolean isProd;

    /**
     * 项目名称
     */
    private String projectName;

    /**
     * 当前环境
     */
    private SystemEnvironmentEnum currentEnvironment;
}
