package org.openats.modules.offer.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;

public abstract class OfferInput {
    @JsonAnySetter
    public final void rejectUnknown(String field, Object value) {
        throw new IllegalArgumentException("不支持的录用请求字段");
    }
}
