package cn.iocoder.yudao.module.showroom.foundation;

import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomApprovalRouteContract;
import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomBackendRootContract;
import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomNotifyPrerequisiteChecker;
import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomPublishContract;
import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomV1ScopeContract;
import cn.iocoder.yudao.module.showroom.foundation.enums.ShowroomFieldTierEnum;
import cn.iocoder.yudao.module.showroom.foundation.meta.ShowroomFieldCatalog;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomFoundationContractTest {

    @Test
    void backendRootShouldBeFrozenAndReadable() {
        assertEquals("yudao-module-showroom", ShowroomBackendRootContract.moduleName());
        assertTrue(ShowroomBackendRootContract.moduleRoot().endsWith("ruoyi-vue-pro/yudao-module-showroom"));
    }

    @Test
    void schemaBaselineShouldDeclareV1ShowroomTablesAndConstraintsOnly() throws Exception {
        String schema = Files.readString(findProjectDir().resolve("sql/showroom/20260519_showroom_v1_schema.sql"));
        List<String> requiredTables = List.of(
                "showroom_company",
                "showroom_company_revision",
                "showroom_product",
                "showroom_product_revision",
                "showroom_product_revision_relation",
                "showroom_hall",
                "showroom_hall_product",
                "showroom_change_request",
                "showroom_change_request_item",
                "showroom_version_audit",
                "showroom_field_assignment",
                "showroom_product_comment",
                "showroom_narration_version",
                "showroom_preview_asset_version"
        );
        for (String table : requiredTables) {
            assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS `" + table + "`"), "Missing table " + table);
        }
        assertTrue(schema.contains("UNIQUE KEY `uk_showroom_hall_product` (`hall_id`, `product_id`)"));
        assertTrue(schema.contains("KEY `idx_showroom_change_request_process` (`process_instance_id`)"));
        assertFalse(schema.contains("CREATE TABLE IF NOT EXISTS `system_notify_"));
        assertFalse(schema.contains("CREATE TABLE IF NOT EXISTS `bpm_"));
        assertFalse(schema.contains("CREATE TABLE IF NOT EXISTS `infra_file"));
        assertFalse(schema.contains("CREATE TABLE IF NOT EXISTS `ai_knowledge"));
    }

    @Test
    void productFieldCatalogShouldExposeBasicAndAdvancedPartitions() {
        assertEquals(ShowroomFieldTierEnum.ADVANCED,
                ShowroomFieldCatalog.productField("registration_certificate").tier());
        assertEquals(ShowroomFieldTierEnum.ADVANCED,
                ShowroomFieldCatalog.productField("clinical_effect").tier());
        assertEquals(ShowroomFieldTierEnum.ADVANCED,
                ShowroomFieldCatalog.productField("fim_status").tier());
        assertEquals(ShowroomFieldTierEnum.BASIC, ShowroomFieldCatalog.productField("name_cn").tier());
        assertEquals(ShowroomFieldTierEnum.BASIC, ShowroomFieldCatalog.productField("name_en").tier());
    }

    @Test
    void publishContractShouldRequireChineseAndEnglishProductNames() {
        assertEquals(Set.of("name_cn", "name_en"), ShowroomPublishContract.requiredProductPublishFields());
    }

    @Test
    void approvalRouteShouldBeFixedAndFailWhenRequiredActorsAreMissing() {
        assertEquals(List.of("EDITOR", "DEPARTMENT_SUPERVISOR", "GAOXIN_APPROVER"),
                ShowroomApprovalRouteContract.fixedRoute());
        assertThrows(IllegalStateException.class,
                () -> ShowroomApprovalRouteContract.validatePrerequisites(10L, null, 30L));
        assertThrows(IllegalStateException.class,
                () -> ShowroomApprovalRouteContract.validatePrerequisites(10L, 20L, null));
    }

    @Test
    void notifyPrerequisitesShouldFailBeforeSendWhenMessagePersistenceIsMissing() {
        assertThrows(IllegalStateException.class,
                () -> ShowroomNotifyPrerequisiteChecker.validateBeforeSend(1L, "SHOWROOM_ASSIGNMENT", null));
        assertThrows(IllegalStateException.class,
                () -> ShowroomNotifyPrerequisiteChecker.validateBeforeSend(1L, "", 100L));
    }

    @Test
    void v1ScopeShouldExcludeKnowledgeEntrypoints() {
        assertTrue(ShowroomV1ScopeContract.excludedEntrypoints().containsAll(
                Set.of("knowledge-base", "q-and-a", "knowledge-graph")));
        assertFalse(ShowroomV1ScopeContract.v1Entrypoints().contains("knowledge-base"));
        assertFalse(ShowroomV1ScopeContract.v1Entrypoints().contains("q-and-a"));
        assertFalse(ShowroomV1ScopeContract.v1Entrypoints().contains("knowledge-graph"));
    }

    private static Path findProjectDir() {
        Path currentDir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        return "yudao-module-showroom".equals(currentDir.getFileName().toString())
                ? currentDir.getParent()
                : currentDir;
    }

}
