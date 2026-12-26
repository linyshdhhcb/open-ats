package org.openats.modules.notification.api;

import org.openats.common.response.ApiResponse;

public interface LoginCodeSender {
    ApiResponse<String> sendLoginCode(String email, String code);
}
