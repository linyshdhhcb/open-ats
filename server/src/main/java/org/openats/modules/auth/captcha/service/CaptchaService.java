package org.openats.modules.auth.captcha.service;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import cn.hutool.core.img.ImgUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import jakarta.annotation.Resource;
import java.awt.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.openats.common.constant.RedisKeyConstants;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.redis.RedisService;
import org.openats.modules.auth.captcha.dto.CaptchaDTO;
import org.openats.modules.auth.captcha.vo.CaptchaVO;
import org.springframework.stereotype.Service;

/**
 * 图形验证码 服务
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Service
public class CaptchaService {

    /**
     * 过期时间：65秒
     */
    private static final long EXPIRE_SECOND = 65L;

    @Resource
    private RedisService redisService;

    /**
     * 生成图形验证码
     * 默认 1 分钟有效期
     */
    public CaptchaVO generateCaptcha() {

        //生成四位验证码
        String captchaText = RandomUtil.randomNumbers(4);

        //定义图形验证码的长、宽、验证码位数、干扰线数量
        LineCaptcha lineCaptcha = CaptchaUtil.createLineCaptcha(125, 43, 4, 80);

        //设置背景颜色
        lineCaptcha.setBackground(new Color(230, 244, 255));

        //生成图片
        Image image = lineCaptcha.createImage(captchaText);

        //转为base64
        String base64Code = ImgUtil.toBase64(image, "jpg");

        /*
         * 返回验证码对象
         * 图片 base64格式
         */
        // uuid 唯一标识
        String uuid = IdUtil.fastSimpleUUID();

        CaptchaVO captchaVO = new CaptchaVO();
        captchaVO.setCaptchaUuid(uuid);
        captchaVO.setCaptchaBase64Image("data:image/jpeg;base64," + base64Code);
        captchaVO.setExpireSeconds(EXPIRE_SECOND);
        String redisCaptchaKey = redisService.generateRedisKey(RedisKeyConstants.Support.CAPTCHA, uuid);
        redisService.set(redisCaptchaKey, captchaText, EXPIRE_SECOND);
        return captchaVO;
    }

    /**
     * 校验图形验证码
     */
    public ApiResponse<String> checkCaptcha(CaptchaDTO captchaForm) {
        if (StringUtils.isBlank(captchaForm.getCaptchaUuid()) || StringUtils.isBlank(captchaForm.getCaptchaCode())) {
            return ApiResponse.userErrorParam("请输入正确验证码");
        }
        String redisCaptchaKey = redisService.generateRedisKey(RedisKeyConstants.Support.CAPTCHA, captchaForm.getCaptchaUuid());
        if (redisService.consumeIfEqual(redisCaptchaKey, captchaForm.getCaptchaCode())) {
            return ApiResponse.ok();
        }
        // 仅区分失败提示，不依据本次查询放行。
        if (!redisService.hasKey(redisCaptchaKey)) {
            return ApiResponse.userErrorParam("验证码已过期，请刷新重试");
        }
        return ApiResponse.userErrorParam("验证码错误，请输入正确的验证码");
    }

}
