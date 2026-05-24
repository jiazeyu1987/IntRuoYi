package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomCompanyRevisionDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductRevisionDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.narration.ShowroomNarrationVersionDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.version.ShowroomVersionBundleDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.asset.ShowroomPreviewAssetVersionDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.asset.ShowroomPreviewAssetVersionMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomCompanyRevisionMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.narration.ShowroomNarrationVersionMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.version.ShowroomVersionBundleMapper;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudienceType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class ShowroomVersionBundleService {

    private static final Logger log = LoggerFactory.getLogger(ShowroomVersionBundleService.class);

    public static final String TARGET_COMPANY = "COMPANY";
    public static final String TARGET_PRODUCT = "PRODUCT";
    public static final String BLOCKER_SCOPE_SELECTED = "SELECTED_VERSION";

    private final ShowroomVersionBundleMapper bundleMapper;
    private final ShowroomCompanyRevisionMapper companyRevisionMapper;
    private final ShowroomProductRevisionMapper productRevisionMapper;
    private final ShowroomNarrationVersionMapper narrationVersionMapper;
    private final ShowroomPreviewAssetVersionMapper previewAssetVersionMapper;

    public ShowroomVersionBundleService(ShowroomVersionBundleMapper bundleMapper,
                                        ShowroomCompanyRevisionMapper companyRevisionMapper,
                                        ShowroomProductRevisionMapper productRevisionMapper,
                                        ShowroomNarrationVersionMapper narrationVersionMapper,
                                        ShowroomPreviewAssetVersionMapper previewAssetVersionMapper) {
        this.bundleMapper = bundleMapper;
        this.companyRevisionMapper = companyRevisionMapper;
        this.productRevisionMapper = productRevisionMapper;
        this.narrationVersionMapper = narrationVersionMapper;
        this.previewAssetVersionMapper = previewAssetVersionMapper;
    }

    public String normalizeTargetType(String targetType) {
        if (TARGET_COMPANY.equalsIgnoreCase(targetType)) {
            return TARGET_COMPANY;
        }
        if (TARGET_PRODUCT.equalsIgnoreCase(targetType)) {
            return TARGET_PRODUCT;
        }
        throw new IllegalStateException("SHOWROOM_VERSION_TARGET_TYPE_INVALID: " + targetType);
    }

    public ShowroomVersionBundleDO requireBundle(String targetType, Long targetId, Long revisionId) {
        ShowroomVersionBundleDO bundle = bundleMapper.selectByTargetAndRevision(targetType, targetId, revisionId);
        if (bundle == null) {
            throw new IllegalStateException("SHOWROOM_VERSION_BUNDLE_NOT_FOUND: " + targetType + ":" + targetId + ":" + revisionId);
        }
        return bundle;
    }

    public List<ShowroomVersionBundleDO> listBundles(String targetType, Long targetId) {
        return bundleMapper.selectListByTarget(targetType, targetId);
    }

    public void insertBundle(ShowroomVersionBundleDO bundle) {
        bundleMapper.insert(bundle);
    }

    public ShowroomVersionBundleDO ensureBundleForPublishedRevision(String targetType,
                                                                   Long targetId,
                                                                   Long revisionId,
                                                                   Long publishedBy,
                                                                   Long copiedFromRevisionId) {
        String normalizedTargetType = normalizeTargetType(targetType);
        ShowroomVersionBundleDO existing = bundleMapper.selectByTargetAndRevision(normalizedTargetType, targetId,
                revisionId);
        if (existing != null) {
            return existing;
        }
        ShowroomVersionBundleDO bundle = TARGET_COMPANY.equals(normalizedTargetType)
                ? buildCompanyBundle(targetId, revisionId, publishedBy, copiedFromRevisionId)
                : buildProductBundle(targetId, revisionId, publishedBy, copiedFromRevisionId);
        bundleMapper.insert(bundle);
        return bundle;
    }

    public List<ShowroomVersionBlocker> diagnoseMissingBundle(String targetType, Long targetId, Long revisionId) {
        List<ShowroomVersionBlocker> blockers = new ArrayList<>();
        if (TARGET_COMPANY.equals(targetType)) {
            ShowroomCompanyRevisionDO revision = companyRevisionMapper.selectById(revisionId);
            if (revision == null || !targetId.equals(revision.getCompanyId())) {
                throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company revision not found");
            }
            if (!hasText(revision.getDisplayNameSnapshot())
                    || !hasText(revision.getDisplayNameEnSnapshot())
                    || !hasText(revision.getCompanyTypeSnapshot())) {
                blockers.add(new ShowroomVersionBlocker("SHOWROOM_VERSION_COMPANY_SNAPSHOT_MISSING",
                        "company revision is missing authoritative display-name/type snapshot",
                        List.of(revisionId), BLOCKER_SCOPE_SELECTED));
            }
            appendNarrationBlockers(blockers, targetType, targetId, revisionId);
            return blockers;
        }
        ShowroomProductRevisionDO revision = productRevisionMapper.selectById(revisionId);
        if (revision == null || !targetId.equals(revision.getProductId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: product revision not found");
        }
        appendNarrationBlockers(blockers, targetType, targetId, revisionId);
        List<?> previewVersions = previewAssetVersionMapper.selectPublishedByTargetAndSourceRevision("PRODUCT", targetId, revisionId);
        if (previewVersions.isEmpty()) {
            blockers.add(new ShowroomVersionBlocker("SHOWROOM_VERSION_CENTER_NOT_READY",
                    "historical product preview asset is missing", List.of(revisionId), BLOCKER_SCOPE_SELECTED));
        } else if (previewVersions.size() > 1) {
            blockers.add(new ShowroomVersionBlocker("SHOWROOM_VERSION_CENTER_NOT_READY",
                    "historical product preview asset has multiple published candidates", List.of(revisionId),
                    BLOCKER_SCOPE_SELECTED));
        }
        return blockers;
    }

    public List<ShowroomVersionBlocker> diagnoseBundleIntegrity(String targetType,
                                                                Long targetId,
                                                                ShowroomVersionBundleDO bundle) {
        List<ShowroomVersionBlocker> blockers = new ArrayList<>();
        Long revisionId = bundle.getRevisionId();
        if (TARGET_COMPANY.equals(targetType)) {
            ShowroomCompanyRevisionDO revision = companyRevisionMapper.selectById(revisionId);
            if (revision == null || !Objects.equals(targetId, revision.getCompanyId())) {
                blockers.add(blocker("SHOWROOM_VERSION_BUNDLE_NOT_FOUND",
                        "company revision no longer matches bundle target", revisionId));
                return blockers;
            }
            if (!hasText(revision.getDisplayNameSnapshot())
                    || !hasText(revision.getDisplayNameEnSnapshot())
                    || !hasText(revision.getCompanyTypeSnapshot())) {
                blockers.add(blocker("SHOWROOM_VERSION_COMPANY_SNAPSHOT_MISSING",
                        "company revision is missing authoritative display-name/type snapshot", revisionId));
            }
        } else {
            ShowroomProductRevisionDO revision = productRevisionMapper.selectById(revisionId);
            if (revision == null || !Objects.equals(targetId, revision.getProductId())) {
                blockers.add(blocker("SHOWROOM_VERSION_BUNDLE_NOT_FOUND",
                        "product revision no longer matches bundle target", revisionId));
                return blockers;
            }
            validatePreviewIntegrity(targetId, bundle, blockers);
        }
        validateNarrationIntegrity(targetType, targetId, bundle.getNarrationZhVersionId(), revisionId,
                ShowroomNarrationLanguage.ZH, blockers);
        validateNarrationIntegrity(targetType, targetId, bundle.getNarrationEnVersionId(), revisionId,
                ShowroomNarrationLanguage.EN, blockers);
        for (ShowroomVersionBlocker blocker : blockers) {
            log.warn("SHOWROOM_VERSION_CENTER_BLOCKER targetType={} targetId={} sourceRevisionId={} selectedRevisionId={} currentContentRevisionId={} currentPublicRevisionId={} releaseId={} operatorUserId={} durationMs={} blockerScope={} blockerCode={}",
                    targetType, targetId, null, revisionId, null, null, null, null, null, blocker.scope(),
                    blocker.blockerCode());
        }
        return blockers;
    }

    private void appendNarrationBlockers(List<ShowroomVersionBlocker> blockers,
                                         String targetType,
                                         Long targetId,
                                         Long revisionId) {
        appendNarrationBlocker(blockers, targetType, targetId, revisionId, ShowroomNarrationLanguage.ZH);
        appendNarrationBlocker(blockers, targetType, targetId, revisionId, ShowroomNarrationLanguage.EN);
    }

    private void appendNarrationBlocker(List<ShowroomVersionBlocker> blockers,
                                        String targetType,
                                        Long targetId,
                                        Long revisionId,
                                        ShowroomNarrationLanguage language) {
        List<?> versions = narrationVersionMapper.selectPublishedByTargetAndSourceRevision(
                targetType, targetId, ShowroomNarrationAudienceType.PUBLIC.name(), language.name(), revisionId);
        if (versions.isEmpty()) {
            blockers.add(new ShowroomVersionBlocker("SHOWROOM_VERSION_CENTER_NOT_READY",
                    "historical " + language.name() + " narration is missing", List.of(revisionId),
                    BLOCKER_SCOPE_SELECTED));
        } else if (versions.size() > 1) {
            blockers.add(new ShowroomVersionBlocker("SHOWROOM_VERSION_CENTER_NOT_READY",
                    "historical " + language.name() + " narration has multiple published candidates",
                    List.of(revisionId), BLOCKER_SCOPE_SELECTED));
        }
    }

    private void validateNarrationIntegrity(String targetType,
                                            Long targetId,
                                            Long bundleNarrationVersionId,
                                            Long revisionId,
                                            ShowroomNarrationLanguage language,
                                            List<ShowroomVersionBlocker> blockers) {
        ShowroomNarrationVersionDO narration = narrationVersionMapper.selectById(bundleNarrationVersionId);
        if (narration == null
                || !Objects.equals(targetId, narration.getTargetId())
                || !Objects.equals(revisionId, narration.getSourceRevisionId())
                || !ShowroomNarrationAudienceType.PUBLIC.name().equals(narration.getAudienceType())
                || !language.name().equals(narration.getLanguage())
                || !"PUBLISHED".equals(narration.getStatus())) {
            blockers.add(blocker("SHOWROOM_VERSION_CENTER_NOT_READY",
                    "bundle " + language.name() + " narration version is missing or no longer readable", revisionId));
        }
    }

    private void validatePreviewIntegrity(Long targetId,
                                          ShowroomVersionBundleDO bundle,
                                          List<ShowroomVersionBlocker> blockers) {
        if (bundle.getReleasePreviewAssetVersionId() == null) {
            blockers.add(blocker("SHOWROOM_VERSION_CENTER_NOT_READY",
                    "bundle product preview asset version is missing", bundle.getRevisionId()));
            return;
        }
        ShowroomPreviewAssetVersionDO preview = previewAssetVersionMapper.selectById(bundle.getReleasePreviewAssetVersionId());
        if (preview == null
                || !Objects.equals(targetId, preview.getTargetId())
                || !Objects.equals(bundle.getRevisionId(), preview.getSourceRevisionId())
                || !"PUBLISHED".equals(preview.getStatus())
                || preview.getImageFileId() == null) {
            blockers.add(blocker("SHOWROOM_VERSION_CENTER_NOT_READY",
                    "bundle product preview asset version is missing or no longer readable", bundle.getRevisionId()));
        }
    }

    private static ShowroomVersionBlocker blocker(String blockerCode, String message, Long revisionId) {
        return new ShowroomVersionBlocker(blockerCode, message, List.of(revisionId), BLOCKER_SCOPE_SELECTED);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private ShowroomVersionBundleDO buildCompanyBundle(Long companyId,
                                                       Long revisionId,
                                                       Long publishedBy,
                                                       Long copiedFromRevisionId) {
        ShowroomCompanyRevisionDO revision = companyRevisionMapper.selectById(revisionId);
        if (revision == null || !Objects.equals(companyId, revision.getCompanyId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company revision not found");
        }
        if (!"PUBLISHED".equals(revision.getStatus())) {
            throw new IllegalStateException("SHOWROOM_VERSION_CENTER_NOT_READY: company revision is not published");
        }
        ShowroomNarrationVersionDO zhNarration = requireSinglePublishedNarration(TARGET_COMPANY, companyId,
                revisionId, ShowroomNarrationLanguage.ZH);
        ShowroomNarrationVersionDO enNarration = requireSinglePublishedNarration(TARGET_COMPANY, companyId,
                revisionId, ShowroomNarrationLanguage.EN);
        return ShowroomVersionBundleDO.builder()
                .targetType(TARGET_COMPANY)
                .targetId(companyId)
                .revisionId(revisionId)
                .revisionNo(revision.getRevisionNo())
                .releasePreviewAssetVersionId(null)
                .narrationZhVersionId(zhNarration.getId())
                .narrationEnVersionId(enNarration.getId())
                .copiedFromRevisionId(copiedFromRevisionId)
                .publishedBy(publishedBy)
                .publishedAt(requirePublishedAt(revision.getPublishedAt(), TARGET_COMPANY, revisionId))
                .build();
    }

    private ShowroomVersionBundleDO buildProductBundle(Long productId,
                                                       Long revisionId,
                                                       Long publishedBy,
                                                       Long copiedFromRevisionId) {
        ShowroomProductRevisionDO revision = productRevisionMapper.selectById(revisionId);
        if (revision == null || !Objects.equals(productId, revision.getProductId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: product revision not found");
        }
        if (!"PUBLISHED".equals(revision.getStatus())) {
            throw new IllegalStateException("SHOWROOM_VERSION_CENTER_NOT_READY: product revision is not published");
        }
        ShowroomPreviewAssetVersionDO preview = requireSinglePublishedPreview(productId, revisionId);
        ShowroomNarrationVersionDO zhNarration = requireSinglePublishedNarration(TARGET_PRODUCT, productId,
                revisionId, ShowroomNarrationLanguage.ZH);
        ShowroomNarrationVersionDO enNarration = requireSinglePublishedNarration(TARGET_PRODUCT, productId,
                revisionId, ShowroomNarrationLanguage.EN);
        return ShowroomVersionBundleDO.builder()
                .targetType(TARGET_PRODUCT)
                .targetId(productId)
                .revisionId(revisionId)
                .revisionNo(revision.getRevisionNo())
                .releasePreviewAssetVersionId(preview.getId())
                .narrationZhVersionId(zhNarration.getId())
                .narrationEnVersionId(enNarration.getId())
                .copiedFromRevisionId(copiedFromRevisionId)
                .publishedBy(publishedBy)
                .publishedAt(requirePublishedAt(revision.getPublishedAt(), TARGET_PRODUCT, revisionId))
                .build();
    }

    private ShowroomNarrationVersionDO requireSinglePublishedNarration(String targetType,
                                                                       Long targetId,
                                                                       Long revisionId,
                                                                       ShowroomNarrationLanguage language) {
        List<ShowroomNarrationVersionDO> versions = narrationVersionMapper.selectPublishedByTargetAndSourceRevision(
                targetType, targetId, ShowroomNarrationAudienceType.PUBLIC.name(), language.name(), revisionId);
        if (versions.isEmpty()) {
            throw new IllegalStateException("SHOWROOM_VERSION_CENTER_NOT_READY: historical " + language.name()
                    + " narration is missing");
        }
        if (versions.size() > 1) {
            throw new IllegalStateException("SHOWROOM_VERSION_CENTER_NOT_READY: historical " + language.name()
                    + " narration has multiple published candidates");
        }
        return versions.get(0);
    }

    private ShowroomPreviewAssetVersionDO requireSinglePublishedPreview(Long productId, Long revisionId) {
        List<ShowroomPreviewAssetVersionDO> versions = previewAssetVersionMapper.selectPublishedByTargetAndSourceRevision(
                TARGET_PRODUCT, productId, revisionId);
        if (versions.isEmpty()) {
            throw new IllegalStateException("SHOWROOM_VERSION_CENTER_NOT_READY: historical product preview asset is missing");
        }
        if (versions.size() > 1) {
            throw new IllegalStateException(
                    "SHOWROOM_VERSION_CENTER_NOT_READY: historical product preview asset has multiple published candidates");
        }
        ShowroomPreviewAssetVersionDO preview = versions.get(0);
        if (preview.getImageFileId() == null) {
            throw new IllegalStateException("SHOWROOM_VERSION_CENTER_NOT_READY: historical product preview asset is missing");
        }
        return preview;
    }

    private static LocalDateTime requirePublishedAt(LocalDateTime publishedAt, String targetType, Long revisionId) {
        if (publishedAt == null) {
            throw new IllegalStateException("SHOWROOM_VERSION_CENTER_NOT_READY: " + targetType
                    + " revision published_at is missing for " + revisionId);
        }
        return publishedAt;
    }

    public record ShowroomVersionBlocker(String blockerCode,
                                         String message,
                                         List<Long> affectedRevisionIds,
                                         String scope) {
    }
}
