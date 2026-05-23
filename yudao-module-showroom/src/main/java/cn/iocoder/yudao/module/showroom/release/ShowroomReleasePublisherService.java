package cn.iocoder.yudao.module.showroom.release;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Service
public class ShowroomReleasePublisherService {

    private final ShowroomReleaseAssembler assembler;
    private final ShowroomReleaseRegistryService registryService;
    private final ShowroomReleaseManifestQueryService manifestQueryService;
    private final ShowroomLegacyWebsiteConfigProjector legacyProjector;
    private final ShowroomReleasePurgeService purgeService;

    public ShowroomReleasePublisherService(ShowroomReleaseAssembler assembler,
                                           ShowroomReleaseRegistryService registryService,
                                           ShowroomReleaseManifestQueryService manifestQueryService,
                                           ShowroomLegacyWebsiteConfigProjector legacyProjector,
                                           ShowroomReleasePurgeService purgeService) {
        this.assembler = assembler;
        this.registryService = registryService;
        this.manifestQueryService = manifestQueryService;
        this.legacyProjector = legacyProjector;
        this.purgeService = purgeService;
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomMaterializedRelease publishRelease(Long operatorUserId, Instant publishedAt) {
        ShowroomReleaseSourceSnapshot snapshot = assembler.resolveSourceSnapshot();
        ShowroomMaterializedRelease release = assembler.materializeRelease(snapshot, publishedAt);
        registryService.persistRelease(release);
        registryService.switchCurrentRelease(release.releaseId());
        selfVerify(release.releaseId(), release.manifestHash(), release.rootDocumentId());
        purgeService.purgeExpiredReleases();
        return release;
    }

    private void selfVerify(String releaseId, String manifestHash, String rootDocumentId) {
        String manifestJson = manifestQueryService.queryManifestJson(releaseId);
        if (!ShowroomReleaseHashSupport.sha256Hex(manifestJson).equals(manifestHash)
                && !manifestJson.contains(manifestHash)) {
            throw new IllegalStateException("SHOWROOM_RELEASE_BROKEN: manifest self verification failed");
        }
        if (manifestQueryService.queryDocumentJson(releaseId, rootDocumentId) == null) {
            throw new IllegalStateException("SHOWROOM_RELEASE_BROKEN: root document self verification failed");
        }
        legacyProjector.queryCurrentLegacyProjection();
    }
}
