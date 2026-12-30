package org.openats;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.openats.infrastructure.logging.LogVariableListener;
import org.openats.infrastructure.web.Ip2RegionListener;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * OpenATS 项目启动类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@EnableCaching
@EnableScheduling
@EnableAspectJAutoProxy(proxyTargetClass = true, exposeProxy = true)
@ComponentScan(OpenAtsApplication.COMPONENT_SCAN)
@MapperScan(value = OpenAtsApplication.COMPONENT_SCAN, annotationClass = Mapper.class)
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class OpenAtsApplication {

    public static final String COMPONENT_SCAN = "org.openats";

    static void checkAdmission(String file) {
        if (file == null) return; // Existing installations without a maintenance gate.
        var path = java.nio.file.Path.of(file);
        try {
            if (file.isBlank() || !java.nio.file.Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    || java.nio.file.Files.size(path) > 32 || !"OPEN".equals(java.nio.file.Files.readString(path).strip()))
                throw new IllegalStateException("Maintenance isolation in effect");
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Cannot verify maintenance admission", failure);
        }
    }

    public static void main(String[] args) {
        checkAdmission(System.getenv("OPENATS_ADMISSION_FILE"));
        SpringApplication application = new SpringApplication(OpenAtsApplication.class);
        // 添加 日志监听器，使 log4j2-spring.xml 可以间接读取到配置文件的属性
        application.addListeners(new LogVariableListener(), new Ip2RegionListener());
        application.run(args);
    }
}
