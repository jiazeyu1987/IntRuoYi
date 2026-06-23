package cn.iocoder.yudao.module.bpm.approval.service.provider;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ApprovalTaskProviderGovernanceTest {

    @Test
    void providerContractDocumentsMandatoryUnifiedApprovalPlatformForNewModules() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/cn/iocoder/yudao/module/bpm/approval/service/provider/ApprovalTaskProvider.java"),
                StandardCharsets.UTF_8);

        assertTrue(source.contains("New approval modules must implement this provider"),
                "ApprovalTaskProvider must document that new approval modules use the unified platform");
        assertTrue(source.contains("Do not create a private approval center"),
                "ApprovalTaskProvider must explicitly forbid private module approval centers");
        assertTrue(source.contains("detailRoute"),
                "ApprovalTaskProvider contract must keep module formal page routing as the processing boundary");
    }
}
