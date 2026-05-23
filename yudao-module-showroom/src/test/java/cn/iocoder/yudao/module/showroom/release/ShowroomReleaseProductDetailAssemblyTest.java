package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomReleaseProductDetailAssemblyTest extends AbstractShowroomReleaseDbTest {

    @Test
    void shouldAssembleProductDetailDocument() throws Exception {
        ShowroomMaterializedRelease release = publishReleaseFixture();
        Long productId = release.sourceSnapshot().productsById().keySet().iterator().next();

        Map<String, Object> body = JsonUtils.parseObject(
                manifestQueryService.queryDocumentJson(release.releaseId(), "product-detail-" + productId), Map.class);

        assertEquals("product-detail", body.get("kind"));
        assertEquals(String.valueOf(productId), body.get("productId"));
        assertEquals("产品中文讲解", body.get("subtitleZh"));
        assertEquals("English product narration", body.get("subtitleEn"));
        Map<String, Object> audioZh = castMap(body.get("audioZh"));
        assertEquals("product-" + productId + "-audio-zh", audioZh.get("assetId"));
        List<Map<String, Object>> bilingualFields = castList(body.get("bilingualPublicFields"));
        assertTrue(bilingualFields.stream().anyMatch(field -> "name".equals(field.get("fieldCode"))));
        assertTrue(bilingualFields.stream().anyMatch(field -> "target_market".equals(field.get("fieldCode"))));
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
