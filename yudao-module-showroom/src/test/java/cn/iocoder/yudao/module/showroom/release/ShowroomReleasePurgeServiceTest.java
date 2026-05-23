package cn.iocoder.yudao.module.showroom.release;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ShowroomReleasePurgeServiceTest extends AbstractShowroomReleaseDbTest {

    @Test
    void shouldPurgeOnlyOldestReleaseOutsideRetentionWindow() throws Exception {
        seedPublishedFixture();
        ShowroomMaterializedRelease release1 = publishReleaseFixture(Instant.parse("2026-05-23T10:15:00Z"));
        mockFile(103L, 11L, "showroom/product/preview.png", "image/png", "product-preview-v2");
        ShowroomMaterializedRelease release2 = publishReleaseFixture(Instant.parse("2026-05-23T10:16:00Z"));
        ShowroomMaterializedRelease release3 = publishReleaseFixture(Instant.parse("2026-05-23T10:17:00Z"));
        ShowroomMaterializedRelease release4 = publishReleaseFixture(Instant.parse("2026-05-23T10:18:00Z"));

        assertEquals(3, releaseMapper.selectPublishedOrderByPublishedAtDesc().size());
        assertNotNull(tombstoneMapper.selectByResource("release", release1.releaseId()));
        assertNotNull(tombstoneMapper.selectByResource("document",
                release1.releaseId() + ":" + ShowroomReleaseConstants.DOCUMENT_ID_WEBSITE_INDEX));
        assertNull(tombstoneMapper.selectByResource("release", release2.releaseId()));
        assertNull(tombstoneMapper.selectByResource("release", release3.releaseId()));
        assertNull(tombstoneMapper.selectByResource("release", release4.releaseId()));
        assertEquals(release4.releaseId(),
                releasePointerMapper.selectByPointerKey(ShowroomReleaseConstants.POINTER_KEY).getReleaseId());
        assertEquals(7, releaseAssetRefMapper.selectListByReleaseId(release2.releaseId()).size());
    }
}
