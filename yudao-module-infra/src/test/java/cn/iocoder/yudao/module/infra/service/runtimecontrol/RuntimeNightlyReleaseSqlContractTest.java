package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RuntimeNightlyReleaseSqlContractTest {

    private static final Path SQL_PATH = Path.of(System.getProperty("user.dir"))
            .resolve("../sql/mysql/20260612_runtime_nightly_release_job.sql")
            .normalize();

    @Test
    void seedSqlShouldCreateEnabledRuntimeNightlyReleaseJobIdempotently() throws Exception {
        assertTrue(Files.isRegularFile(SQL_PATH), "nightly release job seed SQL must exist");
        String sql = Files.readString(SQL_PATH, StandardCharsets.UTF_8);

        assertTrue(sql.contains("runtimeNightlyReleaseJob"), "seed SQL must target runtimeNightlyReleaseJob");
        assertTrue(sql.contains("0 0 2 * * ?"), "seed SQL must default to 02:00 daily Quartz cron");
        assertTrue(sql.contains("WHERE NOT EXISTS"), "seed SQL must not overwrite customized existing jobs");
        assertTrue(sql.contains("`status`, `handler_name`, `handler_param`, `cron_expression`"),
                "seed SQL must explicitly set job status, handler, params, and cron");
        assertTrue(sql.contains("1, 'runtimeNightlyReleaseJob', ''"),
                "seed SQL must insert the job as enabled with empty default params");
        assertTrue(sql.contains("b'0'"), "seed SQL must preserve non-deleted bit literal style");
    }
}
