package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseTombstoneDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseAssetMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseAssetRefMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseDocumentMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseTombstoneMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ShowroomReleasePurgeService {

    private final ShowroomReleaseMapper releaseMapper;
    private final ShowroomReleaseDocumentMapper documentMapper;
    private final ShowroomReleaseAssetMapper assetMapper;
    private final ShowroomReleaseAssetRefMapper assetRefMapper;
    private final ShowroomReleaseTombstoneMapper tombstoneMapper;

    public ShowroomReleasePurgeService(ShowroomReleaseMapper releaseMapper,
                                       ShowroomReleaseDocumentMapper documentMapper,
                                       ShowroomReleaseAssetMapper assetMapper,
                                       ShowroomReleaseAssetRefMapper assetRefMapper,
                                       ShowroomReleaseTombstoneMapper tombstoneMapper) {
        this.releaseMapper = releaseMapper;
        this.documentMapper = documentMapper;
        this.assetMapper = assetMapper;
        this.assetRefMapper = assetRefMapper;
        this.tombstoneMapper = tombstoneMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void purgeExpiredReleases() {
        List<cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseDO> releases =
                releaseMapper.selectPublishedOrderByPublishedAtDesc();
        if (releases.size() <= ShowroomReleaseConstants.RETAIN_COUNT) {
            return;
        }
        List<cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseDO> toPurge =
                releases.subList(ShowroomReleaseConstants.RETAIN_COUNT, releases.size());
        for (var release : toPurge) {
            LocalDateTime purgedAt = LocalDateTime.now(ZoneOffset.UTC);
            insertTombstone(ShowroomReleaseConstants.RESOURCE_TYPE_RELEASE, release.getReleaseId(),
                    "retention-window", purgedAt);
            for (var document : documentMapper.selectListByReleaseId(release.getReleaseId())) {
                insertTombstone(ShowroomReleaseConstants.RESOURCE_TYPE_DOCUMENT,
                        release.getReleaseId() + ":" + document.getDocumentId(), "retention-window", purgedAt);
                documentMapper.deleteById(document.getId());
            }
            for (var ref : assetRefMapper.selectListByReleaseId(release.getReleaseId())) {
                assetRefMapper.deleteById(ref.getId());
                if (assetRefMapper.countRetainedByAsset(ref.getAssetId(), ref.getContentHash()) == 0) {
                    insertTombstone(ShowroomReleaseConstants.RESOURCE_TYPE_ASSET,
                            ref.getAssetId() + ":" + ref.getContentHash(), "retention-window", purgedAt);
                    var asset = assetMapper.selectByAssetIdAndContentHash(ref.getAssetId(), ref.getContentHash());
                    if (asset != null) {
                        assetMapper.deleteById(asset.getId());
                    }
                }
            }
            release.setStatus(ShowroomReleaseConstants.RELEASE_STATUS_PURGED);
            releaseMapper.updateById(release);
        }
    }

    private void insertTombstone(String resourceType, String resourceKey, String reason, LocalDateTime purgedAt) {
        if (tombstoneMapper.selectByResource(resourceType, resourceKey) != null) {
            return;
        }
        tombstoneMapper.insert(ShowroomReleaseTombstoneDO.builder()
                .resourceType(resourceType)
                .resourceKey(resourceKey)
                .purgedAt(purgedAt)
                .reason(reason)
                .build());
    }
}
