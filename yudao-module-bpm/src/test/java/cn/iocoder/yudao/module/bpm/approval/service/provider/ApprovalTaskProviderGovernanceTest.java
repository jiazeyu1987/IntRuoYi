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

    @Test
    void phase4GovernanceDocumentsProvideStandardTemplateAndMigrationInventory() throws Exception {
        String standard = Files.readString(Path.of(
                "../docs/engineering/unified-approval-platform-adapter-standard.md"), StandardCharsets.UTF_8);
        String template = Files.readString(Path.of(
                "../docs/engineering/unified-approval-platform-adapter-template.md"), StandardCharsets.UTF_8);
        String inventory = Files.readString(Path.of(
                "../docs/engineering/unified-approval-platform-migration-inventory.md"), StandardCharsets.UTF_8);

        assertTrue(standard.contains("ApprovalModuleIntegrationGuard"),
                "standard must name the Phase 4 fail-fast integration guard");
        assertTrue(standard.contains("不得再自建审批中心"),
                "standard must keep the no-private-approval-center rule");
        assertTrue(template.contains("ApprovalTaskProvider"),
                "template must include the provider implementation entry point");
        assertTrue(template.contains("RED"),
                "template must require strict RED before GREEN");
        assertTrue(inventory.contains("MES 报工审批"),
                "inventory must include remaining MES feedback approval migration candidate");
        assertTrue(inventory.contains("P0"),
                "inventory must include migration priority");
    }
}
