package cn.iocoder.yudao.module.showroom.release;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ShowroomReleaseCurrentApiTest extends AbstractShowroomReleaseDbTest {

    @Resource
    private ShowroomReleaseManifestQueryService manifestQueryService;

    @Test
    void shouldExposeCurrentReleaseProbe() {
        assertNotNull(manifestQueryService);
    }
}
