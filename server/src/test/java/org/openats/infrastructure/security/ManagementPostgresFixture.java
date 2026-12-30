package org.openats.infrastructure.security;

import jakarta.servlet.Filter;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.mybatis.spring.annotation.MapperScan;
import org.openats.infrastructure.config.CacheConfig;
import org.openats.infrastructure.config.DataSourceConfig;
import org.openats.infrastructure.config.MybatisPlusConfig;
import org.openats.infrastructure.config.RedisConfig;
import org.openats.infrastructure.config.SystemEnvironmentConfig;
import org.openats.infrastructure.config.UrlConfig;
import org.openats.infrastructure.handler.GlobalExceptionHandler;
import org.openats.infrastructure.redis.RedisService;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.infrastructure.security.encryption.service.SmApiEncryptService;
import org.openats.infrastructure.security.session.IsolatedRedis;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.system.health.config.HeartbeatConfig;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.AnnotatedBeanDefinitionReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.mock;

/** Per-class stores. The application uses its pool and mappers, assertions use a separate JDBC connection. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class ManagementPostgresFixture {
    @EnableWebMvc
    @EnableCaching
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @MapperScan(value = "org.openats.modules", annotationClass = Mapper.class)
    @ComponentScan(value = "org.openats.modules", excludeFilters =
            @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = HeartbeatConfig.class))
    @Import({DataSourceConfig.class, MybatisPlusConfig.class, SystemEnvironmentConfig.class, UrlConfig.class,
            CacheConfig.class, RedisConfig.class, RedisService.class, SmApiEncryptService.class, GlobalExceptionHandler.class})
    static class ManagementServices {
        @Bean
        DataSourceTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }

    private final GenericWebApplicationContext context = new GenericWebApplicationContext();
    private IsolatedPostgres postgres;

    protected final JdbcTemplate restoreSnapshot() throws Exception { return postgres.restoreSnapshot(); }
    protected final void restartFixtureDatabase() throws Exception { postgres.restartForRecoveryCheck(); }
    private IsolatedRedis redis;
    protected JdbcTemplate db;
    protected MockMvc mvc;

    @BeforeAll
    final void startManagementServices(@TempDir Path directory) throws Exception {
        postgres = new IsolatedPostgres(directory);
        var source = postgres.start();
        db = new JdbcTemplate(source);
        redis = IsolatedRedis.start(directory);
        // MockEnvironment has no system or process properties. Never inherit developer connections.
        var env = new MockEnvironment()
                .withProperty("spring.profiles.active", "test")
                .withProperty("spring.mail.username", "test@example.invalid")
                .withProperty("spring.datasource.url", source.getUrl())
                .withProperty("spring.datasource.username", source.getUsername())
                .withProperty("spring.datasource.password", source.getPassword())
                .withProperty("file.storage.local.upload-path", directory.resolve("files").toString());
        new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yaml"))
                .forEach(env.getPropertySources()::addLast);
        context.setEnvironment(env);
        context.setServletContext(new MockServletContext());
        var beans = context.getBeanFactory();
        beans.registerSingleton("redisConnectionFactory", redis.template().getRequiredConnectionFactory());
        beans.registerSingleton("stringRedisTemplate", redis.template());
        beans.registerSingleton("javaMailSender", mock(JavaMailSender.class));
        registerTestBeans(beans);
        new AnnotatedBeanDefinitionReader(context).register(ManagementServices.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    protected void registerTestBeans(org.springframework.beans.factory.config.ConfigurableListableBeanFactory beans) {}

    protected final <T> T bean(Class<T> type) {
        return context.getBean(type);
    }

    protected final StaffPrincipal login(long employee, boolean admin, String... actions) {
        return StaffTestIdentity.login(employee, admin, null, actions);
    }

    @AfterEach
    final void clearTestIdentity() {
        StaffTestIdentity.clear();
    }

    @AfterAll
    final void stopManagementServices() throws Exception {
        try (var database = postgres; var cache = redis) {
            context.close();
        }
    }
}
