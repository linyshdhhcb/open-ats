package org.openats.modules.opening.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;

public abstract class OpeningInput {
    @JsonAnySetter
    public final void rejectUnknown(String field, Object value) {
        throw new IllegalArgumentException("不支持的职位请求字段");
    }
}
