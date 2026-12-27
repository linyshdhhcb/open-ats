package org.openats.modules.notification.message.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.openats.common.constant.SystemApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.validation.ValidateList;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.notification.message.dto.MessageSendDTO;
import org.openats.modules.notification.message.service.MessageService;
import org.openats.modules.notification.message.vo.MessageVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 后管 消息路由
 *
 * @date: 2025/04/09 20:55
 */
@Tag(name = SystemApiTagConstants.System.SYSTEM_MESSAGE)
@RestController
public class MessageAdminController {

    @Autowired
    private MessageService messageService;

    @Operation(summary = "通知消息-新建  ")
    @PostMapping("/message/sendMessages")
    @PreAuthorize("@permission.has('system:message:send')")
    public ApiResponse<String> sendMessages(@RequestBody @Valid ValidateList<MessageSendDTO> messageList) {
        messageService.sendMessage(messageList);
        return ApiResponse.ok();
    }

    @Operation(summary = "通知消息-分页查询   ")
    @PostMapping("/message/query")
    @PreAuthorize("@permission.has('system:message:query')")
    public ApiResponse<PageResult<MessageVO>> query(@RequestBody @Valid MessageQueryDTO queryForm) {
        return ApiResponse.ok(messageService.query(queryForm));
    }

    @Operation(summary = "通知消息-删除   ")
    @GetMapping("/message/delete/{messageId}")
    @PreAuthorize("@permission.has('system:message:delete')")
    public ApiResponse<String> delete(@PathVariable Long messageId) {
        return messageService.delete(messageId);
    }

}
