package org.openats.infrastructure.config;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.openats.common.constant.StringConstants;
import org.openats.common.model.CurrentStaff;
import org.openats.infrastructure.security.duplicate.RepeatSubmitAspect;
import org.openats.infrastructure.security.duplicate.ticket.RepeatSubmitRedisTicket;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * 重复提交配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Configuration
public class RepeatSubmitConfig {

    @Resource
    private CurrentStaff identity;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Bean
    public RepeatSubmitAspect repeatSubmitAspect() {
        RepeatSubmitRedisTicket ticket = new RepeatSubmitRedisTicket(redisTemplate, this::ticket);
        return new RepeatSubmitAspect(ticket);
    }

    /**
     * 获取指明某个用户的凭证
     */
    private String ticket(HttpServletRequest request) {
        Long userId = identity.currentStaffId();
        if (null == userId) {
            return StringConstants.EMPTY;
        }
        return request.getServletPath() + "_" + userId;
    }
}
