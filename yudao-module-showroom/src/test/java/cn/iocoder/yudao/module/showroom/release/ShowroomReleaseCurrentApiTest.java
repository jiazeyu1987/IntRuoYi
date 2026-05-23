package cn.iocoder.yudao.module.showroom.release;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomReleaseCurrentApiTest extends AbstractShowroomReleaseDbTest {

    @Test
    void shouldReturnServiceUnavailableErrorEnvelopeWhenCurrentReleaseIsMissing() {
        var response = manifestQueryService.getCurrentResponse(new HttpHeaders());

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertTrue(response.getBody().contains("SHOWROOM_RELEASE_UNAVAILABLE"));
        assertTrue(response.getBody().contains("Current release is unavailable."));
    }

    @Test
    void shouldExposeCurrentReleaseProbeAfterPublish() throws Exception {
        var release = publishReleaseFixture();

        var response = manifestQueryService.getCurrentResponse(new HttpHeaders());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("\"releaseId\":\"" + release.releaseId() + "\""));
        assertTrue(response.getBody().contains("\"manifestHash\":\"" + release.manifestHash() + "\""));
    }
}
