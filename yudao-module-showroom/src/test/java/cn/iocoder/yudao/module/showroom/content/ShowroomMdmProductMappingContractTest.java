package cn.iocoder.yudao.module.showroom.content;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomMdmProductMappingContractTest {

    @Test
    void showroomMappingIsExposedThroughAdminControllerAndMdmApi() throws Exception {
        String controller = readRepoFile("yudao-module-showroom/src/main/java/cn/iocoder/yudao/module/showroom/"
                + "controller/admin/ShowroomAdminController.java");
        String mappingService = readRepoFile("yudao-module-showroom/src/main/java/cn/iocoder/yudao/module/showroom/"
                + "content/service/ShowroomMdmProductMappingService.java");
        String mdmApi = readRepoFile("yudao-module-mdm/src/main/java/cn/iocoder/yudao/module/mdm/api/product/"
                + "MdmProductApi.java");
        String migration = readRepoFile("sql/mysql/20260607_product_master_data.sql");

        assertTrue(controller.contains("@GetMapping(\"/product/mdm-mapping-preview\")"));
        assertTrue(controller.contains("@PostMapping(\"/product/mdm-mapping-confirm\")"));
        assertTrue(controller.contains("mdm:product:map-showroom"));
        assertTrue(mappingService.contains("CREATE_FROM_SHOWROOM"));
        assertTrue(mappingService.contains("MATCH_BY_PRODUCT_CODE"));
        assertTrue(mappingService.contains("UPDATE_BOUND_MASTER"));
        assertTrue(mappingService.contains("SHOWROOM_MDM_MAPPING_CHANGED"));
        assertTrue(mdmApi.contains("getProductByProductCode"));
        assertTrue(mdmApi.contains("saveProductFromShowroom"));
        assertTrue(mdmApi.contains("MdmProductShowroomSyncReqDTO"));
        assertTrue(migration.contains("mdm:product:map-showroom"));
    }

    private String readRepoFile(String relativePath) throws Exception {
        return Files.readString(resolveRepoFile(relativePath), StandardCharsets.UTF_8);
    }

    private Path resolveRepoFile(String relativePath) {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            Path candidate = current.resolve(relativePath);
            if (Files.exists(candidate)) {
                return candidate;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("REPO_FILE_MISSING: " + relativePath);
    }

}
