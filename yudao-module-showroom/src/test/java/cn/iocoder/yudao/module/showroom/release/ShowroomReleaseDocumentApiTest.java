package cn.iocoder.yudao.module.showroom.release;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomReleaseDocumentApiTest extends AbstractShowroomReleaseDbTest {

    @Test
    void shouldExposeWebsiteIndexAndProductDetailDocuments() throws Exception {
        ShowroomMaterializedRelease release = publishReleaseFixture();
        String productDetailDocumentId = "product-detail-" + release.sourceSnapshot().productsById().keySet().iterator().next();

        var websiteIndex = releaseController.getDocument(release.releaseId(),
                ShowroomReleaseConstants.DOCUMENT_ID_WEBSITE_INDEX, new HttpHeaders());
        var productDetail = releaseController.getDocument(release.releaseId(), productDetailDocumentId, new HttpHeaders());

        assertEquals(HttpStatus.OK, websiteIndex.getStatusCode());
        assertEquals(HttpStatus.OK, productDetail.getStatusCode());
        assertTrue(String.valueOf(websiteIndex.getHeaders().getCacheControl()).contains("immutable"));
        assertTrue(String.valueOf(productDetail.getHeaders().getCacheControl()).contains("immutable"));
    }
}
