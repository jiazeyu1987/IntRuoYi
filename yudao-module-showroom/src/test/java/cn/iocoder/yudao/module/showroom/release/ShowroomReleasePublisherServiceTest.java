package cn.iocoder.yudao.module.showroom.release;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ShowroomReleasePublisherServiceTest extends AbstractShowroomReleaseDbTest {

    @Resource
    private ShowroomReleasePublisherService publisherService;

    @Test
    void shouldPublishImmutableReleaseFromPublishedSourceSnapshot() throws Exception {
        PublishedFixture fixture = seedPublishedFixture();

        var release = publisherService.publishRelease(900L, fixture.publishedAt());

        assertNotNull(release);
    }
}
