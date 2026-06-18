package cn.iocoder.yudao.module.mes;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProEdhrReleasePrecheckContractTest {

    private static final Path ROOT = resolveRepoRoot();

    @Test
    void controllerExposesOnlyPrecheckFirstSlice() throws Exception {
        String source = read("yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/batchrecord/MesProEdhrReleaseController.java");

        assertTrue(source.contains("@RequestMapping(\"/mes/pro/edhr-release\")"));
        assertTrue(source.contains("@GetMapping(\"/page\")"));
        assertTrue(source.contains("@GetMapping(\"/get\")"));
        assertTrue(source.contains("@PostMapping(\"/precheck\")"));
        assertTrue(source.contains("@GetMapping(\"/check-item/page\")"));
        assertTrue(source.contains("mes:pro-edhr-release:query"));
        assertTrue(source.contains("mes:pro-edhr-release:precheck"));

        assertFalse(source.contains("/submit"));
        assertFalse(source.contains("/approve"));
        assertFalse(source.contains("/reject"));
        assertFalse(source.contains("/withdraw"));
        assertFalse(source.contains("/intervene"));
    }

    @Test
    void serviceKeepsStructuredGateAndDoesNotApproveRelease() throws Exception {
        String source = read("yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/batchrecord/MesProEdhrReleaseServiceImpl.java");

        assertTrue(source.contains("CHECK_DHR_COMPLETENESS"));
        assertTrue(source.contains("CHECK_INSPECTION_RESULT"));
        assertTrue(source.contains("CHECK_DEVIATION_CLOSED"));
        assertTrue(source.contains("CHECK_REWORK_CLOSED"));
        assertTrue(source.contains("CHECK_SCRAP_RECORDED"));
        assertTrue(source.contains("CHECK_INVENTORY_CONSISTENCY"));
        assertTrue(source.contains("closeOpenByReleaseTransactionId"));
        assertTrue(source.contains("STATUS_PRECHECK_FAILED"));

        assertFalse(source.contains("submitRelease"));
        assertFalse(source.contains("approveRelease"));
        assertFalse(source.contains("return true;"));
    }

    @Test
    void sqlKeepsRequiredReleaseObjectsAndPermissions() throws Exception {
        String sql = read("sql/mysql/20260618_mes_edhr_release_precheck_engine.sql");

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `mes_pro_edhr_release_transaction`"));
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `mes_pro_edhr_release_check_item`"));
        assertTrue(sql.contains("mes:pro-edhr-release:query"));
        assertTrue(sql.contains("mes:pro-edhr-release:precheck"));
        assertTrue(sql.contains("mes:pro-edhr-release:approve"));
        assertTrue(sql.contains("Invalid system_tenant_package.menu_ids JSON; cannot merge eDHR release menus"));
        assertFalse(sql.toUpperCase().contains("DROP TABLE"));
        assertFalse(sql.toUpperCase().contains("INSERT IGNORE"));
    }

    private String read(String relativePath) throws Exception {
        Path path = ROOT.resolve(relativePath);
        assertTrue(Files.exists(path), relativePath + " must exist");
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static Path resolveRepoRoot() {
        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        if (Files.exists(current.resolve("sql/mysql"))) {
            return current;
        }
        return current.getParent();
    }
}
