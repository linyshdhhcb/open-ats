package org.openats.infrastructure.security;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assumptions.abort;

/** Own a disposable loopback-only cluster. Never use application connection settings. */
final class IsolatedPostgres implements AutoCloseable {
    private static final String HOST = "127.0.0.1";
    private static final String EXTENSION = File.separatorChar == '\\' ? ".exe" : "";
    private static final String CONTROL_SECONDS = "150";
    private static final long PROCESS_SECONDS = 180;
    private final Path bin;
    private final Path parent;
    private final Path root;
    private final Path data;
    private String password;
    private int port;

    IsolatedPostgres(Path temp) throws IOException {
        bin = Arrays.stream(System.getenv("PATH").split(File.pathSeparator))
                .map(Path::of).filter(Path::isAbsolute)
                .filter(path -> Files.isExecutable(path.resolve("initdb" + EXTENSION))
                        && Files.isExecutable(path.resolve("pg_ctl" + EXTENSION)))
                .findFirst().orElseGet(() -> abort("Isolated PostgreSQL tests require initdb and pg_ctl on PATH"));
        // JUnit disposes @TempDir even after a failed shutdown. Own a separate,
        // uniquely allocated sibling so it cannot unlink a live database.
        parent = temp.toRealPath().getParent();
        root = Files.createTempDirectory(parent, "openats-pg-").toRealPath();
        data = root.resolve("data");
    }

    DriverManagerDataSource start() throws Exception {
        Path baseline = Path.of("database/baseline.sql");
        String schema = Files.readString(Files.exists(baseline) ? baseline : Path.of("..").resolve(baseline));
        password = UUID.randomUUID().toString();
        Path passwordFile = Files.writeString(root.resolve("init.pw"), password + "\n");
        try {
            // The new empty cluster is disposable. Normal PostgreSQL durability remains enabled during tests.
            run("initdb", "--no-sync", "-D", data.toString(), "-U", "fixture_owner", "--no-locale", "-E", "UTF8",
                    "--auth=scram-sha-256", "--pwfile=" + passwordFile);
        } finally {
            Files.deleteIfExists(passwordFile);
        }

        try (var socket = new ServerSocket(0, 1, InetAddress.getByName(HOST))) {
            port = socket.getLocalPort();
        }
        Files.writeString(data.resolve("postgresql.conf"), """

                listen_addresses = '127.0.0.1'
                unix_socket_directories = ''
                port = %d
                """.formatted(port), StandardOpenOption.APPEND);
        run("pg_ctl", "-D", data.toString(), "-w", "-t", CONTROL_SECONDS, "-l", root.resolve("server.log").toString(), "start");

        String url = "jdbc:postgresql://" + HOST + ":" + port + "/";
        var admin = new JdbcTemplate(new DriverManagerDataSource(url + "postgres", "fixture_owner", password));
        Path actual = Path.of(admin.queryForObject("show data_directory", String.class));
        if (!Files.isSameFile(actual, data)) {
            throw new IllegalStateException("Unexpected PostgreSQL data directory");
        }
        admin.execute("create database openats_fixture");
        var source = new DriverManagerDataSource(url + "openats_fixture", "fixture_owner", password);
        new JdbcTemplate(source).execute(schema);
        return source;
    }

    /** Only the browser fixture invokes this after its final request, before the test-owned cluster is disposed. */
    void restartForRecoveryCheck() throws Exception {
        var owner = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:postgresql://" + HOST + ":" + port + "/postgres", "fixture_owner", password));
        if (!root.getParent().equals(parent) || !root.equals(root.toRealPath()) || Files.isSymbolicLink(data)
                || !Files.isSameFile(data, Path.of(owner.queryForObject("show data_directory", String.class))))
            throw new IOException("Unexpected disposable PostgreSQL directory");
        var before = owner.queryForObject("select pg_postmaster_start_time()", java.sql.Timestamp.class);
        run("pg_ctl", "-D", data.toString(), "-w", "-t", CONTROL_SECONDS, "-m", "fast", "stop");
        run("pg_ctl", "-D", data.toString(), "-w", "-t", CONTROL_SECONDS, "-l", root.resolve("server.log").toString(), "start");
        var after = owner.queryForObject("select pg_postmaster_start_time()", java.sql.Timestamp.class);
        if (after == null || !after.after(before)) throw new IOException("Disposable PostgreSQL restart not confirmed");
    }

    JdbcTemplate restoreSnapshot() throws Exception {
        String name="copy_"+UUID.randomUUID().toString().replace("-","");
        String url="jdbc:postgresql://"+HOST+":"+port+"/";
        var admin=new JdbcTemplate(new DriverManagerDataSource(url+"postgres","fixture_owner",password));
        if (!Files.isSameFile(data,Path.of(admin.queryForObject("show data_directory",String.class))))
            throw new IllegalStateException("Unexpected fixture directory");
        admin.execute("CREATE DATABASE "+name+" TEMPLATE template0");
        var archive=root.resolve(name+".dump");
        run("pg_dump","-Fc","-h",HOST,"-p",String.valueOf(port),"-U","fixture_owner","-d","openats_fixture","-f",archive.toString());
        run("pg_restore","--exit-on-error","--single-transaction","-h",HOST,"-p",String.valueOf(port),"-U","fixture_owner","-d",name,archive.toString());
        return new JdbcTemplate(new DriverManagerDataSource(url+name,"fixture_owner",password));
    }

    private void run(String tool, String... args) throws IOException, InterruptedException {
        var builder = new ProcessBuilder(bin.resolve(tool + EXTENSION).toString());
        builder.command().addAll(Arrays.asList(args));
        builder.environment().keySet().removeIf(key -> key.toUpperCase(Locale.ROOT).startsWith("PG"));
        if (tool.equals("pg_dump") || tool.equals("pg_restore")) builder.environment().put("PGPASSWORD",password);
        var child = builder.directory(root.toFile()).redirectErrorStream(true)
                .redirectOutput(root.resolve("control.log").toFile()).start();
        try {
            if (!child.waitFor(PROCESS_SECONDS, TimeUnit.SECONDS))
                throw new IOException("Temporary PostgreSQL " + tool + " timed out after " + PROCESS_SECONDS + "s");
            if (child.exitValue()!=0)
                throw new IOException("Temporary PostgreSQL " + tool + " exited with status " + child.exitValue());
        } finally {
            if (child.isAlive()) child.destroyForcibly().waitFor();
        }
    }

    @Override
    public void close() throws Exception {
        if (Files.notExists(root)) return;
        if (!root.getParent().equals(parent) || !root.equals(root.toRealPath())
                || !root.getFileName().toString().startsWith("openats-pg-") || Files.isSymbolicLink(data))
            throw new IOException("Unexpected temporary PostgreSQL path");
        Path pid = data.resolve("postmaster.pid");
        if (Files.exists(pid)) {
            // A failed pg_ctl must leave the cluster intact for diagnosis.
            run("pg_ctl", "-D", data.toString(), "-w", "-t", CONTROL_SECONDS, "-m", "fast", "stop");
        }
        if (!Files.notExists(pid)) throw new IOException("Temporary PostgreSQL shutdown unconfirmed: " + root);
        // Windows may retain a handle to the final pg_ctl redirection for a moment.
        for (int attempt=0; ; attempt++) {
            try {
                org.springframework.util.FileSystemUtils.deleteRecursively(root);
                return;
            } catch (java.nio.file.FileSystemException busy) {
                if (attempt>=25 || File.separatorChar!='\\') throw busy;
                Thread.sleep(100);
            }
        }
    }
}
