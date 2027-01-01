package org.openats.modules.application.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.openats.modules.application.service.IntakeService;
import org.openats.modules.application.dto.IntakeDTO;
import lombok.RequiredArgsConstructor;
import org.openats.common.annotation.NoNeedLogin;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.PortalDTO;
import org.openats.modules.application.dto.GuestDTO;
import org.openats.modules.application.service.GuestService;
import org.openats.modules.application.service.PortalService;
import org.openats.modules.application.vo.PortalVO;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class PortalController {
    private final PortalService service;

    @NoNeedLogin
    @Operation(summary = "本人确认入职计划、延期、补交资料或放弃")
    @PostMapping("/portal/joining")
    public ApiResponse<PortalVO> joining(@RequestHeader(value="X-Portal-Session",defaultValue="") String session,
            @Valid @RequestBody org.openats.modules.application.api.Joining.Command input) {
        return service.joining(session,input);
    }

    @NoNeedLogin
    @Operation(summary = "本人答复已发放录用")
    @PostMapping("/portal/respond")
    public ApiResponse<PortalVO> respond(@RequestHeader(value="X-Portal-Session", defaultValue="") String session,
            @Valid @RequestBody org.openats.modules.application.api.OnlineOffer.Reply input) {
        return service.respond(session, input);
    }

    @NoNeedLogin
    @Operation(summary = "撤回本人应聘")
    @PostMapping("/portal/withdraw/{version}")
    public ApiResponse<PortalVO> withdraw(@RequestHeader(value="X-Portal-Session", defaultValue="") String session,
            @PathVariable Long version) {
        return service.withdraw(session, version);
    }

    @NoNeedLogin
    @Operation(summary = "本人预约或改期")
    @PostMapping("/portal/book")
    public ApiResponse<PortalVO> book(@RequestHeader(value="X-Portal-Session", defaultValue="") String session,
            @Valid @RequestBody PortalDTO.Book input) {
        return service.book(session, input);
    }
    private final IntakeService intake;
    private final GuestService guest;

    @NoNeedLogin
    @Operation(summary = "开始免注册投递")
    @PostMapping("/portal/guest/start")
    public ApiResponse<GuestService.Access> start(HttpServletRequest request, @Valid @RequestBody GuestDTO.Start input) {
        return guest.start(input,request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary = "核对单份续填凭据")
    @PostMapping("/portal/guest/resume")
    public ApiResponse<GuestService.Access> resume(HttpServletRequest request, @Valid @RequestBody GuestDTO.Resume input) {
        return guest.resume(input,request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary = "核对单次投递回执")
    @PostMapping("/portal/guest/receipt")
    public ApiResponse<IntakeService.State> receipt(@RequestHeader(value="X-Portal-Session",defaultValue="") String session) {
        return intake.guestReceipt(session);
    }

    @NoNeedLogin
    @Operation(summary = "退出单稿编辑")
    @PostMapping("/portal/guest/exit")
    public ApiResponse<Void> exit(@RequestHeader(value="X-Portal-Session",defaultValue="") String session) {
        return guest.exit(session,false);
    }

    @NoNeedLogin
    @Operation(summary = "放弃未提交的免注册草稿")
    @PostMapping("/portal/guest/discard")
    public ApiResponse<Void> discard(@RequestHeader(value="X-Portal-Session",defaultValue="") String session) {
        return guest.exit(session,true);
    }

    @NoNeedLogin
    @Operation(summary = "本人提交补充材料")
    @PostMapping("/portal/supplement")
    public ApiResponse<Void> supplement(@RequestHeader(value="X-Portal-Session", defaultValue="") String session,
            @Valid @RequestBody IntakeDTO.Supplement input) {
        return intake.supplement(session, input);
    }

    @NoNeedLogin
    @Operation(summary = "读取已核验申请")
    @PostMapping("/portal/intake")
    public ApiResponse<IntakeService.State> intake(
            @RequestHeader(value = "X-Portal-Session", defaultValue = "") String session) {
        return intake.state(session);
    }

    @NoNeedLogin
    @Operation(summary = "保存本人草稿")
    @PostMapping("/portal/save")
    public ApiResponse<IntakeService.State> save(
            @RequestHeader(value = "X-Portal-Session", defaultValue = "") String session,
            @Valid @RequestBody IntakeDTO.Save input) {
        return intake.write(session, input, false);
    }

    @NoNeedLogin
    @Operation(summary = "正式提交本人申请")
    @PostMapping("/portal/submit")
    public ApiResponse<IntakeService.State> submit(
            @RequestHeader(value = "X-Portal-Session", defaultValue = "") String session,
            @Valid @RequestBody IntakeDTO.Save input) {
        return intake.write(session, input, true);
    }

    @NoNeedLogin
    @Operation(summary = "上传本人草稿原件")
    @PostMapping("/portal/upload")
    public ApiResponse<java.util.Map<String,String>> upload(
            @RequestHeader(value = "X-Portal-Session", defaultValue = "") String session,
            @Valid @RequestBody IntakeDTO.File input) {
        return intake.upload(session, input);
    }


    @NoNeedLogin
    @Operation(summary = "创建独立草稿核验范围")
    @PostMapping("/portal/draft")
    public ApiResponse<String> draft(HttpServletRequest request,
            @Valid @RequestBody PortalDTO.Draft input) {
        return service.draft(input, request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary = "请求人工核实联系渠道")
    @PostMapping("/portal/review")
    public ApiResponse<Void> review(HttpServletRequest request, @Valid @RequestBody PortalDTO.Reference input) {
        return service.review(input, request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary = "发送本人核验邮件")
    @PostMapping("/portal/request")
    public ApiResponse<Void> request(HttpServletRequest request,
            @Valid @RequestBody PortalDTO.Reference input) {
        return service.request(input, request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary = "一次兑换核验凭据")
    @PostMapping("/portal/verify")
    public ApiResponse<String> verify(HttpServletRequest request,
            @Valid @RequestBody PortalDTO.Verification input) {
        return service.verify(input, request.getRemoteAddr());
    }

    @NoNeedLogin
    @Operation(summary = "查看单份本人记录")
    @PostMapping("/portal/profile")
    public ApiResponse<PortalVO> profile(@RequestHeader(value = "X-Portal-Session", defaultValue = "") String session) {
        return service.profile(session);
    }

    @NoNeedLogin
    @Operation(summary = "请求变更联系邮箱")
    @PostMapping("/portal/change")
    public ApiResponse<Void> change(@RequestHeader(value = "X-Portal-Session", defaultValue = "") String session,
            @Valid @RequestBody PortalDTO.Change input) {
        return service.change(session, input);
    }

    @NoNeedLogin
    @Operation(summary = "确认新旧邮箱")
    @PostMapping("/portal/confirm")
    public ApiResponse<String> confirm(@RequestHeader(value = "X-Portal-Session", defaultValue = "") String session,
            @Valid @RequestBody PortalDTO.Confirmation input) {
        return service.confirm(session, input);
    }

    @NoNeedLogin
    @Operation(summary = "授予或撤销储备用途")
    @PostMapping("/portal/consent")
    public ApiResponse<PortalVO> consent(@RequestHeader(value = "X-Portal-Session", defaultValue = "") String session,
            @Valid @RequestBody PortalDTO.Consent input) {
        return service.consent(session, input);
    }

    @NoNeedLogin
    @Operation(summary = "退出本人访问")
    @PostMapping("/portal/logout")
    public ApiResponse<Void> logout(@RequestHeader(value = "X-Portal-Session", defaultValue = "") String session) {
        return service.logout(session);
    }
}
