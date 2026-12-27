package org.openats.modules.recruiting.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/** 不接受由前端补写的经办人、角色、状态或核准结果。 */
public abstract class RecruitingInput {
    @JsonAnySetter
    public final void rejectUnknown(String key, Object value) {
        throw new IllegalArgumentException("不支持的招聘请求字段");
    }
}
