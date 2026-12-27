package org.openats.infrastructure.security.session;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.abort;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/** 每个测试类独享一个仅监听回环地址的临时 Redis，完全忽略本机业务配置。 */
public final class IsolatedRedis implements AutoCloseable {
    private static final String HOST = "127.0.0.1";
    private final Process server;
    private final Path workDir;
    private LettuceConnectionFactory factory;
    private StringRedisTemplate template;

    private IsolatedRedis(Process server, Path workDir) {
        this.server = server;
        this.workDir = workDir;
    }

    public static IsolatedRedis start(Path directory) throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName(HOST))) {
            port = socket.getLocalPort();
        }
        Path dir = Files.createTempDirectory(directory, "redis-");
        String password = UUID.randomUUID().toString();
        Path config = Files.writeString(dir.resolve("redis.conf"), """
                bind 127.0.0.1
                port %d
                requirepass %s
                appendonly no
                save ""
                """.formatted(port, password));
        Process process;
        try {
            process = new ProcessBuilder("redis-server", config.toAbsolutePath().toString()).directory(dir.toFile())
                    .redirectErrorStream(true).start();
        } catch (IOException unavailable) {
            return abort("Isolated Redis tests require redis-server on PATH");
        }
        var fixture = new IsolatedRedis(process, dir);
        try {
            fixture.connect(port, password);
            Files.delete(config);
            return fixture;
        } catch (Exception | Error failure) {
            try {
                fixture.close();
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    private void connect(int port, String password) throws Exception {
        // Do not connect until the process we just started has bound its own port.
        long deadline = System.nanoTime() + SECONDS.toNanos(12);
        // Read the child pipe instead of holding a log file open during Windows temp cleanup.
        var output = server.inputReader();
        while (true) {
            assertTrue(server.isAlive() && System.nanoTime() < deadline, "Temporary Redis did not start");
            if (!output.ready()) {
                Thread.sleep(30);
                continue;
            }
            String line = output.readLine();
            if (line != null && line.toLowerCase(Locale.ROOT).contains("ready to accept connections")) break;
        }
        var settings = new RedisStandaloneConfiguration(HOST, port);
        settings.setPassword(password);
        factory = new LettuceConnectionFactory(settings);
        factory.afterPropertiesSet();
        try (var connection = factory.getConnection()) {
            var info = connection.serverCommands().info("server");
            assertEquals(Long.toString(server.pid()), info.getProperty("process_id"));
        }
        template = new StringRedisTemplate(factory);
    }

    public StringRedisTemplate template() {
        return template;
    }

    @Override
    public void close() throws IOException {
        try {
            if (factory != null) factory.destroy();
        } finally {
            server.destroy();
            try {
                if (!server.waitFor(5, SECONDS)) server.destroyForcibly().waitFor();
                removeWorkDir();
            } catch (InterruptedException interrupted) {
                server.destroyForcibly();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void removeWorkDir() throws IOException, InterruptedException {
        // Windows 可能在子进程结束后才释放工作目录句柄。仅重试删除本实例的空目录。
        long deadline = System.nanoTime() + SECONDS.toNanos(5);
        while (true) {
            try {
                Files.deleteIfExists(workDir.resolve("redis.conf"));
                Files.deleteIfExists(workDir);
                break;
            } catch (FileSystemException busy) {
                if (System.nanoTime() >= deadline) throw busy;
                Thread.sleep(50);
            }
        }
    }
}
