package org.openats.modules.application.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;

public abstract class ApplicationInput {
    @JsonAnySetter
    public final void rejectUnknown(String field, Object value) {
        throw new IllegalArgumentException("不支持的应聘请求字段");
    }
}
