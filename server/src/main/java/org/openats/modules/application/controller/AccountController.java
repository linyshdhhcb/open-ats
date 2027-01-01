package org.openats.modules.application.controller;

import java.util.Map;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.annotation.NoNeedLogin;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.PortalDTO;
import org.openats.modules.application.mapper.AccountMapper;
import org.openats.modules.application.service.AccountService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AccountController {
    private final AccountService service;
    public record Login(@Email @NotBlank @Size(max=120) String email,@NotBlank @Size(max=64) String proof,
                        @NotNull @Pattern(regexp="[0-9a-f]{64}") String personal, boolean enroll) {}
    public record Target(@Positive @NotNull Long id) {}

    @NoNeedLogin
    @Operation(summary="官网公开品牌")
    @PostMapping("/portal/account/site")
    public ApiResponse<Map<String,String>> site() {
        return ApiResponse.ok(service.site());
    }

    @NoNeedLogin
    @Operation(summary="发送账号登录邮件")
    @PostMapping("/portal/account/send")
    public ApiResponse<Void> send(@Valid @RequestBody PortalDTO.Change body,HttpServletRequest request) {
        return service.request(body.email(),request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary="核验账号邮箱")
    @PostMapping("/portal/account/login")
    public ApiResponse<String> login(@Valid @RequestBody Login body,HttpServletRequest request) {
        return service.login(body.email(),body.proof(),body.personal(),body.enroll(),request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary="本人申请列表")
    @PostMapping("/portal/account/mine")
    public ApiResponse<List<AccountMapper.Item>> mine(@RequestHeader(value="X-Portal-Session",defaultValue="") String session) {
        return service.mine(session);
    }

    @NoNeedLogin
    @Operation(summary="本人账号创建草稿")
    @PostMapping("/portal/account/draft")
    public ApiResponse<String> draft(@RequestHeader(value="X-Portal-Session",defaultValue="") String session,
            @Valid @RequestBody Target body,HttpServletRequest request) {
        return service.draft(session,body.id(),request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary="打开所属申请")
    @PostMapping("/portal/account/open")
    public ApiResponse<String> open(@RequestHeader(value="X-Portal-Session",defaultValue="") String session,
            @Valid @RequestBody Target body) {
        return service.open(session,body.id());
    }

    @NoNeedLogin
    @Operation(summary="单份核验绑定")
    @PostMapping("/portal/account/bind")
    public ApiResponse<Void> bind(@RequestHeader(value="X-Portal-Session",defaultValue="") String session,
            @Valid @RequestBody PortalDTO.Verification body,HttpServletRequest request) {
        return service.bind(session,body,request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary="退出本人账号")
    @PostMapping("/portal/account/logout")
    public ApiResponse<Void> logout(@RequestHeader(value="X-Portal-Session",defaultValue="") String session) {
        return service.logout(session);
    }
}
