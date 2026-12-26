package org.openats.modules.file.api;

import org.openats.common.response.ApiResponse;

public interface AvatarUrls {
    ApiResponse<String> getFileUrl(String fileKey);
}
