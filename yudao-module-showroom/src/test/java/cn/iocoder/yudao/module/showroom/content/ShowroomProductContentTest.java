package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomContentService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomProductContentTest {

    private final ShowroomContentService contentService = new ShowroomContentService();

    @Test
    void productMayRemainIncompleteButPublishRequiresChineseAndEnglishNames() {
        ShowroomProductRevision incomplete = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-001", "", null, Map.of("target_market", "global")));

        assertTrue(contentService.getProduct(incomplete.productId()).incomplete());
        IllegalStateException missingName = assertThrows(IllegalStateException.class,
                () -> contentService.publishProductRevision(incomplete.revisionId(), 902L));
        assertTrue(missingName.getMessage().contains("SHOWROOM_REQUIRED_FIELD_MISSING"));

        ShowroomProductRevision complete = contentService.saveProductDraft(new ShowroomProductDraft(
                incomplete.productId(), "P-001", "胰岛素注射液", "Insulin Injection",
                Map.of("target_market", "global")));
        ShowroomProductRevision published = contentService.publishProductRevision(complete.revisionId(), 902L);

        assertEquals(complete.revisionId(), published.revisionId());
        assertEquals(complete.revisionId(), contentService.getProduct(complete.productId()).currentRevisionId().orElseThrow());
        assertTrue(contentService.versionAudits("PRODUCT", complete.productId()).stream()
                .anyMatch(audit -> "name_cn".equals(audit.fieldCode())));
        assertTrue(contentService.versionAudits("PRODUCT", complete.productId()).stream()
                .anyMatch(audit -> "name_en".equals(audit.fieldCode())));
    }

}
