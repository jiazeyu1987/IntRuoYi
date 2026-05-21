package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallProductMapping;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(ShowroomPersistentContentService.class)
class ShowroomPersistentContentServiceTest extends BaseDbUnitTest {

    @Resource
    private ShowroomPersistentContentService contentService;

    @Test
    void companyDraftShouldPersistAndPublishToCurrentRevision() {
        assertTrue(contentService.findCurrentOrLatestCompanyRevision().isEmpty());

        var draft = contentService.saveCompanyDraft(new ShowroomCompanyDraft(
                null, "MAIN", "瑛泰展厅", "Yingtai Showroom", Map.of("development_history", "草稿发展史")));

        var latestDraft = contentService.findCurrentOrLatestCompanyRevision().orElseThrow();
        assertEquals(draft.revisionId(), latestDraft.revisionId());
        assertEquals("DRAFT", latestDraft.status());

        var published = contentService.publishCompanyRevision(draft.revisionId(), 901L);
        assertEquals(published.revisionId(), contentService.requireCurrentCompanyRevision().revisionId());
        assertFalse(contentService.versionAudits("COMPANY", published.companyId()).isEmpty());
        assertEquals("草稿发展史", JsonUtils.parseObject(
                contentService.versionAudits("COMPANY", published.companyId()).get(0).newValueJson(),
                Map.class).get("value"));
    }

    @Test
    void companyDraftShouldPersistOptionalCoverImageField() {
        var draft = contentService.saveCompanyDraft(new ShowroomCompanyDraft(
                null, "MAIN", "盈泰展厅", "Yingtai Showroom",
                Map.of("cover_image", "/admin-api/infra/file/28/get/showroom/company/cover.png")));

        var revision = contentService.findCurrentOrLatestCompanyRevision().orElseThrow();
        assertEquals(draft.revisionId(), revision.revisionId());
        assertEquals("/admin-api/infra/file/28/get/showroom/company/cover.png",
                revision.fields().get("cover_image"));
    }

    @Test
    void productDraftShouldPersistLatestRevisionAndRequireNamesBeforePublish() {
        var incomplete = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-001", "", null, Map.of("target_market", "public")));

        assertTrue(contentService.getProduct(incomplete.productId()).incomplete());
        assertEquals(incomplete.revisionId(),
                contentService.getCurrentOrLatestProductRevision(incomplete.productId()).revisionId());
        IllegalStateException missingName = assertThrows(IllegalStateException.class,
                () -> contentService.publishProductRevision(incomplete.revisionId(), 902L));
        assertTrue(missingName.getMessage().contains("SHOWROOM_REQUIRED_FIELD_MISSING"));

        var complete = contentService.saveProductDraft(new ShowroomProductDraft(
                incomplete.productId(), "P-001", "导管鞘组", "Introducer Sheath Set",
                Map.of("target_market", "public", "registration_certificate", "注册证信息")));
        var published = contentService.publishProductRevision(complete.revisionId(), 902L);

        assertEquals(published.revisionId(),
                contentService.requireCurrentProductRevision(complete.productId()).revisionId());
        assertTrue(contentService.versionAudits("PRODUCT", complete.productId()).stream()
                .anyMatch(audit -> "name_cn".equals(audit.fieldCode())));
        assertTrue(contentService.versionAudits("PRODUCT", complete.productId()).stream()
                .anyMatch(audit -> "registration_certificate".equals(audit.fieldCode())));
    }

    @Test
    void productDraftShouldPersistOptionalCoverImageField() {
        var draft = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-COVER-001", "封面产品", "Covered Product",
                Map.of("cover_image", "/admin-api/infra/file/28/get/showroom/product/cover.png")));

        var revision = contentService.getCurrentOrLatestProductRevision(draft.productId());
        assertEquals("/admin-api/infra/file/28/get/showroom/product/cover.png",
                revision.fields().get("cover_image"));
    }

    @Test
    void hallMappingsShouldPersistInDisplayOrder() {
        var productA = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-101", "产品A", "Product A", Map.of()));
        var productB = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-102", "产品B", "Product B", Map.of()));

        var hall = contentService.createHall("hall_01", "心内介植入展厅", "Cardiology Implant Hall", "", "");
        contentService.replaceHallProductMappings(hall.hallId(), List.of(
                new ShowroomHallProductMapping(productB.productId(), 2),
                new ShowroomHallProductMapping(productA.productId(), 1)
        ));

        var persisted = contentService.getHall(hall.hallId());
        assertEquals(List.of(productA.productId(), productB.productId()),
                persisted.productMappings().stream().map(ShowroomHallProductMapping::productId).toList());
        assertEquals(1, contentService.listHalls().size());
    }

    @Test
    void hallMappingsShouldAllowSavingTheSameProductSetTwice() {
        var productA = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-201", "产品C", "Product C", Map.of()));
        var productB = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "P-202", "产品D", "Product D", Map.of()));

        var hall = contentService.createHall("hall_02", "反复保存展厅", "Repeat Save Hall", "", "");
        var mappings = List.of(
                new ShowroomHallProductMapping(productA.productId(), 1),
                new ShowroomHallProductMapping(productB.productId(), 2)
        );

        contentService.replaceHallProductMappings(hall.hallId(), mappings);
        var persisted = contentService.replaceHallProductMappings(hall.hallId(), mappings);

        assertEquals(List.of(productA.productId(), productB.productId()),
                persisted.productMappings().stream().map(ShowroomHallProductMapping::productId).toList());
    }

}
