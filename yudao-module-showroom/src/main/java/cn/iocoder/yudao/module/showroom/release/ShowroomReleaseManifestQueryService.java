package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseAssetDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseAssetRefDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseDocumentDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleasePointerDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseAssetMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseAssetRefMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseDocumentMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleasePointerMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.release.ShowroomReleaseTombstoneMapper;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class ShowroomReleaseManifestQueryService {

    private final ShowroomReleasePointerMapper pointerMapper;
    private final ShowroomReleaseMapper releaseMapper;
    private final ShowroomReleaseDocumentMapper documentMapper;
    private final ShowroomReleaseAssetMapper assetMapper;
    private final ShowroomReleaseAssetRefMapper assetRefMapper;
    private final ShowroomReleaseTombstoneMapper tombstoneMapper;

    public ShowroomReleaseManifestQueryService(ShowroomReleasePointerMapper pointerMapper,
                                               ShowroomReleaseMapper releaseMapper,
                                               ShowroomReleaseDocumentMapper documentMapper,
                                               ShowroomReleaseAssetMapper assetMapper,
                                               ShowroomReleaseAssetRefMapper assetRefMapper,
                                               ShowroomReleaseTombstoneMapper tombstoneMapper) {
        this.pointerMapper = pointerMapper;
        this.releaseMapper = releaseMapper;
        this.documentMapper = documentMapper;
        this.assetMapper = assetMapper;
        this.assetRefMapper = assetRefMapper;
        this.tombstoneMapper = tombstoneMapper;
    }

    public ShowroomReleaseCurrentView queryCurrent() {
        ShowroomReleasePointerDO pointer = pointerMapper.selectByPointerKey(ShowroomReleaseConstants.POINTER_KEY);
        if (pointer == null) {
            throw new ShowroomReleaseApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "SHOWROOM_RELEASE_UNAVAILABLE", "Current release is unavailable.", false, Map.of());
        }
        ShowroomReleaseDO release = releaseMapper.selectByReleaseId(pointer.getReleaseId());
        if (release == null || documentMapper.selectByReleaseIdAndDocumentId(release.getReleaseId(),
                release.getRootDocumentId()) == null) {
            throw new ShowroomReleaseApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "SHOWROOM_RELEASE_BROKEN", "Current release metadata is unreadable.", false,
                    Map.of("releaseId", pointer.getReleaseId()));
        }
        ShowroomReleaseCurrentPayload payload = new ShowroomReleaseCurrentPayload(
                release.getReleaseId(),
                release.getSchemaVersion(),
                release.getManifestHash(),
                DateTimeFormatter.ISO_INSTANT.format(release.getPublishedAt().toInstant(ZoneOffset.UTC)),
                release.getRootDocumentId(),
                release.getDocumentCount(),
                release.getAssetCount(),
                release.getInstallBytes()
        );
        return new ShowroomReleaseCurrentView(payload,
                "\"" + release.getReleaseId() + ":" + release.getManifestHash() + "\"",
                release.getPublishedAt().toInstant(ZoneOffset.UTC));
    }

    public ResponseEntity<String> getCurrentResponse(HttpHeaders headers) {
        try {
            ShowroomReleaseCurrentView current = queryCurrent();
            CacheControl cacheControl = CacheControl.maxAge(15, TimeUnit.SECONDS).cachePublic().mustRevalidate();
            if (ShowroomReleaseHttpSupport.matchesEtag(headers, current.etag())
                    || ShowroomReleaseHttpSupport.matchesLastModified(headers, current.publishedAt())) {
                return ShowroomReleaseHttpSupport.notModified(current.etag(), current.publishedAt(), cacheControl);
            }
            return ShowroomReleaseHttpSupport.jsonOk(JsonUtils.toJsonString(current.payload()), current.etag(),
                    current.publishedAt(), cacheControl);
        }
        catch (ShowroomReleaseApiException exception) {
            return ShowroomReleaseHttpSupport.error(exception);
        }
    }

    public String queryManifestJson(String releaseId) {
        return queryManifestView(releaseId).bodyJson();
    }

    public ResponseEntity<String> getManifestResponse(String releaseId, HttpHeaders headers) {
        try {
            ManifestView manifest = queryManifestView(releaseId);
            CacheControl cacheControl = CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable();
            if (ShowroomReleaseHttpSupport.matchesEtag(headers, manifest.etag())
                    || ShowroomReleaseHttpSupport.matchesLastModified(headers, manifest.lastModified())) {
                return ShowroomReleaseHttpSupport.notModified(manifest.etag(), manifest.lastModified(), cacheControl);
            }
            return ShowroomReleaseHttpSupport.jsonOk(manifest.bodyJson(), manifest.etag(), manifest.lastModified(),
                    cacheControl);
        }
        catch (ShowroomReleaseApiException exception) {
            return ShowroomReleaseHttpSupport.error(exception);
        }
    }

    public ResponseEntity<String> getDocumentResponse(String releaseId, String documentId, HttpHeaders headers) {
        try {
            DocumentView document = queryDocumentView(releaseId, documentId);
            CacheControl cacheControl = CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable();
            if (ShowroomReleaseHttpSupport.matchesEtag(headers, document.etag())
                    || ShowroomReleaseHttpSupport.matchesLastModified(headers, document.lastModified())) {
                return ShowroomReleaseHttpSupport.notModified(document.etag(), document.lastModified(), cacheControl);
            }
            return ShowroomReleaseHttpSupport.jsonOk(document.bodyJson(), document.etag(), document.lastModified(),
                    cacheControl);
        }
        catch (ShowroomReleaseApiException exception) {
            return ShowroomReleaseHttpSupport.error(exception);
        }
    }

    public ResponseEntity<?> getAssetResponse(String assetId, String contentHash, HttpHeaders headers) {
        try {
            AssetView asset = queryAsset(assetId, contentHash);
            if (ShowroomReleaseHttpSupport.matchesEtag(headers, asset.etag())
                    || ShowroomReleaseHttpSupport.matchesLastModified(headers, asset.lastModified())) {
                return ShowroomReleaseHttpSupport.notModified(asset.etag(), asset.lastModified(),
                        CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable());
            }
            return ShowroomReleaseHttpSupport.binaryOk(asset.body(), asset.contentType(), asset.etag(),
                    asset.lastModified());
        } catch (ShowroomReleaseApiException exception) {
            return ShowroomReleaseHttpSupport.error(exception);
        }
    }

    public ManifestView queryManifestView(String releaseId) {
        if (tombstoneMapper.selectByResource(ShowroomReleaseConstants.RESOURCE_TYPE_RELEASE, releaseId) != null) {
            throw new ShowroomReleaseApiException(HttpStatus.GONE, "SHOWROOM_RELEASE_PURGED",
                    "Release " + releaseId + " has been purged.", false, Map.of("releaseId", releaseId));
        }
        ShowroomReleaseDO release = releaseMapper.selectByReleaseId(releaseId);
        if (release == null) {
            throw new ShowroomReleaseApiException(HttpStatus.NOT_FOUND, "SHOWROOM_RELEASE_NOT_FOUND",
                    "Release " + releaseId + " does not exist.", false, Map.of("releaseId", releaseId));
        }
        if (documentMapper.selectByReleaseIdAndDocumentId(releaseId, release.getRootDocumentId()) == null) {
            throw new ShowroomReleaseApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SHOWROOM_RELEASE_BROKEN",
                    "Release " + releaseId + " manifest is broken.", false, Map.of("releaseId", releaseId));
        }
        List<Map<String, Object>> documents = documentMapper.selectListByReleaseId(releaseId).stream()
                .map(document -> {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("documentId", document.getDocumentId());
                    map.put("kind", document.getKind());
                    if (document.getProductId() != null) {
                        map.put("productId", String.valueOf(document.getProductId()));
                    }
                    map.put("contentHash", document.getContentHash());
                    map.put("bytes", document.getBytes());
                    return map;
                })
                .toList();
        List<ShowroomReleaseAssetRefDO> assetRefs = assetRefMapper.selectListByReleaseId(releaseId);
        Map<String, List<String>> referencedBy = new LinkedHashMap<>();
        Map<String, ShowroomReleaseAssetDO> assetsByKey = new LinkedHashMap<>();
        for (ShowroomReleaseAssetRefDO ref : assetRefs) {
            String key = assetKey(ref.getAssetId(), ref.getContentHash());
            List<String> documentIds = referencedBy.computeIfAbsent(key, ignored -> new ArrayList<>());
            if (!documentIds.contains(ref.getDocumentId())) {
                documentIds.add(ref.getDocumentId());
            }
            if (!assetsByKey.containsKey(key)) {
                ShowroomReleaseAssetDO asset = assetMapper.selectManifestAssetByAssetIdAndContentHash(
                        ref.getAssetId(), ref.getContentHash());
                if (asset == null) {
                    throw new ShowroomReleaseApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                            "SHOWROOM_RELEASE_BROKEN", "Release " + releaseId + " manifest asset is missing.",
                            false, Map.of("releaseId", releaseId, "assetId", ref.getAssetId(),
                            "contentHash", ref.getContentHash()));
                }
                assetsByKey.put(key, asset);
            }
        }
        List<Map<String, Object>> assets = assetsByKey.entrySet().stream()
                .map(entry -> manifestAssetMap(entry.getValue(), referencedBy.getOrDefault(entry.getKey(), List.of())))
                .toList();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("releaseId", release.getReleaseId());
        payload.put("schemaVersion", release.getSchemaVersion());
        payload.put("publishedAt", DateTimeFormatter.ISO_INSTANT.format(release.getPublishedAt().toInstant(ZoneOffset.UTC)));
        payload.put("rootDocumentId", release.getRootDocumentId());
        payload.put("documents", documents);
        payload.put("assets", assets);
        payload.put("manifestHash", release.getManifestHash());
        return new ManifestView(JsonUtils.toJsonString(payload), "\"" + release.getManifestHash() + "\"",
                release.getPublishedAt().toInstant(ZoneOffset.UTC));
    }

    public String queryDocumentJson(String releaseId, String documentId) {
        return queryDocumentView(releaseId, documentId).bodyJson();
    }

    public DocumentView queryDocumentView(String releaseId, String documentId) {
        if (tombstoneMapper.selectByResource(ShowroomReleaseConstants.RESOURCE_TYPE_RELEASE, releaseId) != null) {
            throw new ShowroomReleaseApiException(HttpStatus.GONE, "SHOWROOM_RELEASE_PURGED",
                    "Release " + releaseId + " has been purged.", false, Map.of("releaseId", releaseId));
        }
        ShowroomReleaseDO release = releaseMapper.selectByReleaseId(releaseId);
        if (release == null) {
            throw new ShowroomReleaseApiException(HttpStatus.NOT_FOUND, "SHOWROOM_RELEASE_NOT_FOUND",
                    "Release " + releaseId + " does not exist.", false, Map.of("releaseId", releaseId));
        }
        ShowroomReleaseDocumentDO document = documentMapper.selectByReleaseIdAndDocumentId(releaseId, documentId);
        if (document == null) {
            throw new ShowroomReleaseApiException(HttpStatus.NOT_FOUND, "SHOWROOM_DOCUMENT_NOT_FOUND",
                    "Document " + documentId + " does not exist.", false,
                    Map.of("releaseId", releaseId, "documentId", documentId));
        }
        if (document.getPayloadJson() == null || document.getPayloadJson().isBlank()) {
            throw new ShowroomReleaseApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SHOWROOM_RELEASE_BROKEN",
                    "Document " + documentId + " is unreadable.", false,
                    Map.of("releaseId", releaseId, "documentId", documentId));
        }
        return new DocumentView(document.getPayloadJson(), "\"" + document.getContentHash() + "\"",
                document.getMaterializedAt().toInstant(ZoneOffset.UTC));
    }

    public AssetView queryAsset(String assetId, String contentHash) {
        String resourceKey = assetId + ":" + contentHash;
        if (tombstoneMapper.selectByResource(ShowroomReleaseConstants.RESOURCE_TYPE_ASSET, resourceKey) != null) {
            throw new ShowroomReleaseApiException(HttpStatus.GONE, "SHOWROOM_ASSET_PURGED",
                    "Asset has been purged.", false, Map.of("assetId", assetId, "contentHash", contentHash));
        }
        ShowroomReleaseAssetDO asset = assetMapper.selectByAssetIdAndContentHash(assetId, contentHash);
        if (asset == null) {
            throw new ShowroomReleaseApiException(HttpStatus.NOT_FOUND, "SHOWROOM_ASSET_NOT_FOUND",
                    "Asset does not exist.", false, Map.of("assetId", assetId, "contentHash", contentHash));
        }
        if (asset.getBinaryContent() == null || asset.getBinaryContent().length == 0
                || !ShowroomReleaseHashSupport.sha256Hex(asset.getBinaryContent()).equals(contentHash)) {
            throw new ShowroomReleaseApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SHOWROOM_ASSET_BROKEN",
                    "Asset is unreadable.", false, Map.of("assetId", assetId, "contentHash", contentHash));
        }
        return new AssetView(asset.getBinaryContent(), asset.getMimeType(),
                "\"" + asset.getContentHash() + "\"", asset.getMaterializedAt().toInstant(ZoneOffset.UTC));
    }

    private Map<String, Object> manifestAssetMap(ShowroomReleaseAssetDO asset, List<String> referencedBy) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("assetId", asset.getAssetId());
        map.put("contentHash", asset.getContentHash());
        map.put("assetType", asset.getAssetType());
        map.put("mimeType", asset.getMimeType());
        map.put("bytes", asset.getBytes());
        map.put("referencedBy", referencedBy);
        return map;
    }

    private static String assetKey(String assetId, String contentHash) {
        return assetId + "\n" + contentHash;
    }

    record AssetView(byte[] body, String contentType, String etag, Instant lastModified) {
    }

    record ManifestView(String bodyJson, String etag, Instant lastModified) {
    }

    record DocumentView(String bodyJson, String etag, Instant lastModified) {
    }
}
