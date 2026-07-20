package cn.iocoder.yudao.module.mes;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProScheduleReplanApprovalContractTest {

    @Test
    void manualReplanMustBeApprovalBackedFormCenterAction() throws Exception {
        Path executorPath = Path.of("src", "main", "java", "cn", "iocoder", "yudao", "module", "mes",
                "service", "pro", "schedule", "MesProScheduleReplanFormEffectExecutor.java");
        assertTrue(Files.exists(executorPath),
                "manual replan must have a MES_SCHEDULE_REPLAN form-center effect/lifecycle executor");

        String executor = Files.readString(executorPath, StandardCharsets.UTF_8);
        assertTrue(executor.contains("implements FormBusinessEffectExecutor, FormControlledActionLifecycleAdapter"));
        assertTrue(executor.contains("EXECUTOR_CODE = \"MES_SCHEDULE_REPLAN\""));
        assertTrue(executor.contains("\"SCHEDULE_REPLAN_SCOPE\""));
        assertTrue(executor.contains("\"REPLAN\""));

        Path policyPath = Path.of("..", "sql", "mysql", "20260720_mes_schedule_replan_form_policy_seed.sql");
        assertTrue(Files.exists(policyPath),
                "manual replan approval must have a release-managed form action policy seed");

        String policy = Files.readString(policyPath, StandardCharsets.UTF_8);
        assertTrue(policy.contains("bpm_form_action_policy"));
        assertTrue(policy.contains("'MES_SCHEDULE_REPLAN'"));
        assertTrue(policy.contains("'SCHEDULE_REPLAN_SCOPE'"));
        assertTrue(policy.contains("'REPLAN'"));
        assertTrue(policy.contains("ACT_RE_PROCDEF"));
        assertTrue(policy.contains("SIGNAL SQLSTATE '45000'"));
    }
}
