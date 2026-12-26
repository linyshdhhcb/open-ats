package org.openats.modules.auth.captcha.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.openats.common.constant.ApiTagConstants;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.web.SupportController;
import org.openats.modules.auth.captcha.service.CaptchaService;
import org.openats.modules.auth.captcha.vo.CaptchaVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 图形验证码业务
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Tag(name = ApiTagConstants.Support.CAPTCHA)
@RestController
public class CaptchaController extends SupportController {

    @Resource
    private CaptchaService captchaService;

    @Operation(summary = "获取图形验证码 ")
    @GetMapping("/captcha")
    public ApiResponse<CaptchaVO> generateCaptcha() {
        return ApiResponse.ok(captchaService.generateCaptcha());
    }

}
