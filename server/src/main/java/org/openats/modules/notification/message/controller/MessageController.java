package org.openats.modules.notification.message.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.model.CurrentStaff;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.notification.message.service.MessageService;
import org.openats.modules.notification.message.vo.MessageVO;
import org.springframework.web.bind.annotation.*;

/**
 * 消息
 *
 * 
 * @date 2024/06/22 20:20
 */
@RestController
@Tag(name = ApiTagConstants.Support.MESSAGE)
public class MessageController extends SupportController {

    @Resource
    private CurrentStaff identity;

    @Resource
    private MessageService messageService;

    @Operation(summary = "分页查询我的消息 @luoyi")
    @PostMapping("/message/queryMyMessage")
    public ApiResponse<PageResult<MessageVO>> query(@RequestBody @Valid MessageQueryDTO queryForm) {
        RequestUser user = identity.currentStaff();
        if(user == null){
            return ApiResponse.userErrorParam("用户未登录");
        }

        queryForm.setPersonal(true);
        queryForm.setSearchCount(false);
        queryForm.setReceiverUserId(user.getUserId());
        queryForm.setReceiverUserType(user.getUserType().getValue());
        return ApiResponse.ok(messageService.query(queryForm));
    }

    @Operation(summary = "查询未读消息数量 @luoyi")
    @GetMapping("/message/getUnreadCount")
    public ApiResponse<Long> getUnreadCount() {
        RequestUser user = identity.currentStaff();
        if(user == null){
            return ApiResponse.userErrorParam("用户未登录");
        }
        return ApiResponse.ok(messageService.getUnreadCount(user.getUserType(), user.getUserId()));
    }

    @Operation(summary = "更新已读 @luoyi")
    @GetMapping("/message/read/{messageId}")
    public ApiResponse<String> updateReadFlag(@PathVariable Long messageId) {
        RequestUser user = identity.currentStaff();
        if(user == null){
            return ApiResponse.userErrorParam("用户未登录");
        }

        messageService.updateReadFlag(messageId, user.getUserType(), user.getUserId());
        return ApiResponse.ok();
    }

}
