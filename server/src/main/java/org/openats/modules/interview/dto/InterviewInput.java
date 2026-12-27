package org.openats.modules.interview.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;

public abstract class InterviewInput {
    @JsonAnySetter
    public final void rejectUnknown(String field, Object value) {
        throw new IllegalArgumentException("不支持的面试请求字段");
    }
}
