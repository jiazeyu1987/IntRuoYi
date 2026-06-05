package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallProductMapping;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationTargetType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomReleaseWebsiteIndexAssemblyTest extends AbstractShowroomReleaseDbTest {

    @Test
    void shouldAssembleWebsiteIndexFromFrozenSnapshot() throws Exception {
        ShowroomMaterializedRelease release = publishReleaseFixture();
        Long productId = release.sourceSnapshot().productsById().keySet().iterator().next();

        Map<String, Object> body = JsonUtils.parseObject(
                manifestQueryService.queryDocumentJson(defaultReleaseScope(), release.releaseId(),
                        ShowroomReleaseConstants.DOCUMENT_ID_WEBSITE_INDEX),
                Map.class);

        assertEquals("website-index", body.get("documentId"));
        Map<String, Object> company = castMap(body.get("company"));
        assertEquals("盈泰医疗", company.get("name"));
        Map<String, Object> homeImage = castMap(company.get("homeImage"));
        assertFalse(homeImage.containsKey("url"));
        List<Map<String, Object>> showrooms = castList(body.get("showrooms"));
        assertEquals(1, showrooms.size());
        assertEquals("CARDIOLOGY", showrooms.getFirst().get("hallCode"));
        Long hallId = release.sourceSnapshot().halls().getFirst().hall().hallId();
        Map<String, Object> hallAudioZh = castMap(showrooms.getFirst().get("audioZh"));
        Map<String, Object> hallAudioEn = castMap(showrooms.getFirst().get("audioEn"));
        assertEquals("hall-" + hallId + "-audio-zh", hallAudioZh.get("assetId"));
        assertEquals("hall-" + hallId + "-audio-en", hallAudioEn.get("assetId"));
        List<Map<String, Object>> products = castList(showrooms.getFirst().get("products"));
        assertEquals(1, products.size());
        assertEquals("product-detail-" + productId, products.getFirst().get("detailDocumentId"));
    }

    @Test
    void shouldFailFastWhenHallDescriptionsAreMissing() throws Exception {
        PublishedFixture fixture = seedPublishedFixture();
        contentService.updateHall(fixture.hallId(), "心内介入展厅", "Cardiology Hall", "", "Hall summary");
        bindDefaultSiteStage();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> publisherService.publishRelease(900L, Instant.parse("2026-05-24T10:15:00Z"),
                        DEFAULT_SITE_KEY, DEFAULT_STAGE));

        assertTrue(exception.getMessage().contains("SHOWROOM_RELEASE_HALL_BLOCKED"));
        assertTrue(exception.getMessage().contains("hallId=" + fixture.hallId()));
        assertTrue(exception.getMessage().contains("SHOWROOM_REQUIRED_FIELD_MISSING: hall description is required"));
    }

    @Test
    void shouldAssembleWebsiteIndexFromReplacedHallMappings() throws Exception {
        PublishedFixture fixture = seedPublishedFixture();
        var retainedProduct = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(fixture.productId(), "product_001", "三通旋塞",
                        "Manifold for Single use",
                        Map.of(
                                "target_market", "冠脉介入",
                                "target_market_en", "Coronary intervention",
                                "pipeline_layout", "心内介入BU",
                                "pipeline_layout_en", "Cardiology BU",
                                "core_selling_points", "中国",
                                "core_selling_points_en", "China",
                                "cover_image",
                                "/admin-api/infra/file/11/get/showroom/product/%E4%BA%A7%E5%93%81%E5%B0%81%E9%9D%A2%E5%9B%BE.png")))
                .revisionId(), 903L);
        publishNarration(ShowroomNarrationTargetType.PRODUCT, retainedProduct.productId(),
                retainedProduct.revisionId(), ShowroomNarrationLanguage.ZH, "三通旋塞中文讲解", 106L);
        publishNarration(ShowroomNarrationTargetType.PRODUCT, retainedProduct.productId(),
                retainedProduct.revisionId(), ShowroomNarrationLanguage.EN, "Manifold narration", 107L);
        var removedProduct = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "product_002", "三通旋塞-ON", "Manifold for Single use-ON",
                        Map.of())).revisionId(), 904L);
        contentService.replaceHallProductMappings(fixture.hallId(), List.of(
                new ShowroomHallProductMapping(retainedProduct.productId(), 1),
                new ShowroomHallProductMapping(removedProduct.productId(), 2)
        ));

        contentService.replaceHallProductMappings(fixture.hallId(), List.of(
                new ShowroomHallProductMapping(retainedProduct.productId(), 1)
        ));
        bindDefaultSiteStage();
        ShowroomMaterializedRelease release = publisherService.publishRelease(900L,
                Instant.parse("2026-05-24T10:15:00Z"), DEFAULT_SITE_KEY, DEFAULT_STAGE);

        Map<String, Object> body = JsonUtils.parseObject(
                manifestQueryService.queryDocumentJson(defaultReleaseScope(), release.releaseId(),
                        ShowroomReleaseConstants.DOCUMENT_ID_WEBSITE_INDEX),
                Map.class);
        List<Map<String, Object>> showrooms = castList(body.get("showrooms"));
        List<Map<String, Object>> products = castList(showrooms.getFirst().get("products"));
        assertEquals(1, products.size());
        assertEquals("product_001", products.getFirst().get("productCode"));
        assertEquals("三通旋塞", products.getFirst().get("nameCn"));
        assertFalse(JsonUtils.toJsonString(body).contains("product_002"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> castList(Object value) {
        return (List<Map<String, Object>>) value;
    }
}
