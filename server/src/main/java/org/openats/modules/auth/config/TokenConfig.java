package org.openats.modules.auth.config;

import cn.dev33.satoken.config.SaTokenConfig;
import jakarta.annotation.Resource;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.context.annotation.Configuration;

/**
 *
 * 三级等保配置初始化后最低活跃频率全局配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Configuration
public class TokenConfig {

    @Resource
    private SecurityPolicy securityPolicy;

    // 此配置会覆盖 application.yaml 中的配置
    @Resource
    public void configSaToken(SaTokenConfig config) {

        config.setActiveTimeout(securityPolicy.getLoginActiveTimeoutSeconds());
    }

}
