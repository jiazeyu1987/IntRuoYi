package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ShowroomReleaseWebsiteIndexAssemblyTest extends AbstractShowroomReleaseDbTest {

    @Test
    void shouldAssembleWebsiteIndexFromFrozenSnapshot() throws Exception {
        ShowroomMaterializedRelease release = publishReleaseFixture();
        Long productId = release.sourceSnapshot().productsById().keySet().iterator().next();

        Map<String, Object> body = JsonUtils.parseObject(
                manifestQueryService.queryDocumentJson(release.releaseId(), ShowroomReleaseConstants.DOCUMENT_ID_WEBSITE_INDEX),
                Map.class);

        assertEquals("website-index", body.get("documentId"));
        Map<String, Object> company = castMap(body.get("company"));
        assertEquals("盈泰医疗", company.get("name"));
        Map<String, Object> homeImage = castMap(company.get("homeImage"));
        assertFalse(homeImage.containsKey("url"));
        List<Map<String, Object>> showrooms = castList(body.get("showrooms"));
        assertEquals(1, showrooms.size());
        assertEquals("CARDIOLOGY", showrooms.getFirst().get("hallCode"));
        List<Map<String, Object>> products = castList(showrooms.getFirst().get("products"));
        assertEquals(1, products.size());
        assertEquals("product-detail-" + productId, products.getFirst().get("detailDocumentId"));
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
