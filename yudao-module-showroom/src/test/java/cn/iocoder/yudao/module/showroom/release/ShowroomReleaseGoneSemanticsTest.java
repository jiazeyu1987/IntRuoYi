package cn.iocoder.yudao.module.showroom.release;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShowroomReleaseGoneSemanticsTest extends AbstractShowroomReleaseDbTest {

    @Test
    void shouldPreferGoneOverNotModifiedForPurgedReleaseDocumentAndAsset() throws Exception {
        seedPublishedFixture();
        ShowroomMaterializedRelease release1 = publishReleaseFixture(Instant.parse("2026-05-23T10:15:00Z"));
        ShowroomMaterializedRelease.MaterializedAsset purgedAsset = release1.assets().stream()
                .filter(asset -> asset.assetId().contains("product-") && asset.assetId().contains("-preview"))
                .findFirst()
                .orElseThrow();
        HttpHeaders manifestHeaders = new HttpHeaders();
        manifestHeaders.add(HttpHeaders.IF_NONE_MATCH, "\"" + release1.manifestHash() + "\"");
        String detailDocumentId = release1.documents().stream()
                .filter(document -> ShowroomReleaseConstants.DOCUMENT_KIND_PRODUCT_DETAIL.equals(document.kind()))
                .findFirst()
                .orElseThrow()
                .documentId();
        String detailHash = release1.documents().stream()
                .filter(document -> detailDocumentId.equals(document.documentId()))
                .findFirst()
                .orElseThrow()
                .contentHash();
        HttpHeaders documentHeaders = new HttpHeaders();
        documentHeaders.add(HttpHeaders.IF_NONE_MATCH, "\"" + detailHash + "\"");
        HttpHeaders assetHeaders = new HttpHeaders();
        assetHeaders.add(HttpHeaders.IF_NONE_MATCH, "\"" + purgedAsset.contentHash() + "\"");

        mockFile(103L, 11L, "showroom/product/preview.png", "image/png", "product-preview-v2");
        publishReleaseFixture(Instant.parse("2026-05-23T10:16:00Z"));
        publishReleaseFixture(Instant.parse("2026-05-23T10:17:00Z"));
        publishReleaseFixture(Instant.parse("2026-05-23T10:18:00Z"));

        assertNotNull(tombstoneMapper.selectByResource("release", release1.releaseId()));
        assertNotNull(tombstoneMapper.selectByResource("asset",
                purgedAsset.assetId() + ":" + purgedAsset.contentHash()));

        ShowroomReleaseApiException manifestException = assertThrows(ShowroomReleaseApiException.class,
                () -> releaseController.getManifest(release1.releaseId(), manifestHeaders));
        ShowroomReleaseApiException documentException = assertThrows(ShowroomReleaseApiException.class,
                () -> releaseController.getDocument(release1.releaseId(), detailDocumentId, documentHeaders));
        var assetResponse = assetController.getAsset(purgedAsset.assetId(), purgedAsset.contentHash(), assetHeaders);

        assertEquals(HttpStatus.GONE, manifestException.getStatus());
        assertEquals(HttpStatus.GONE, documentException.getStatus());
        assertEquals(HttpStatus.GONE, assetResponse.getStatusCode());
    }
}
