package org.openats.infrastructure.reload.model;

import lombok.Data;

/**
 * reload项目
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class ReloadItem {

    /**
     * 项名称
     */
    private String tag;

    /**
     * 参数
     */
    private String args;

    /**
     * 标识
     */
    private String identification;

}
