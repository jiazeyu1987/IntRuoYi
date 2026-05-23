package cn.iocoder.yudao.module.showroom.release;

import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.framework.file.core.utils.FileTypeUtils;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ShowroomReleaseSourceFileReader {

    private static final Pattern ADMIN_FILE_URL = Pattern.compile("^/admin-api/infra/file/(\\d+)/get/(.+)$");

    private final FileMapper fileMapper;
    private final FileService fileService;

    ShowroomReleaseSourceFileReader(FileMapper fileMapper, FileService fileService) {
        this.fileMapper = fileMapper;
        this.fileService = fileService;
    }

    ResolvedBinarySource readFileById(String assetId, String assetType, Long fileId, Long previewAssetVersionId,
                                      Long narrationVersionId) {
        FileDO file = fileMapper.selectById(fileId);
        if (file == null) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: file not found: " + fileId);
        }
        try {
            byte[] bytes = fileService.getFileContent(file.getConfigId(), file.getPath());
            if (bytes == null || bytes.length == 0) {
                throw new IllegalStateException("SHOWROOM_RELEASE_SOURCE_MISSING: source file is empty: " + fileId);
            }
            String mimeType = file.getType();
            if (mimeType == null || mimeType.isBlank()) {
                mimeType = FileTypeUtils.getMineType(bytes, file.getName());
            }
            return new ResolvedBinarySource(assetId, assetType, mimeType, bytes,
                    file.getConfigId() + ":" + file.getPath(), previewAssetVersionId, narrationVersionId);
        } catch (Exception exception) {
            throw new IllegalStateException("SHOWROOM_RELEASE_SOURCE_MISSING: failed to read file " + fileId,
                    exception);
        }
    }

    ResolvedBinarySource readByAdminUrl(String assetId, String assetType, String adminUrl) {
        Matcher matcher = ADMIN_FILE_URL.matcher(adminUrl);
        if (!matcher.matches()) {
            throw new IllegalStateException("SHOWROOM_RELEASE_SOURCE_MISSING: unsupported admin file url " + adminUrl);
        }
        Long configId = Long.valueOf(matcher.group(1));
        String path = matcher.group(2);
        try {
            byte[] bytes = fileService.getFileContent(configId, path);
            if (bytes == null || bytes.length == 0) {
                throw new IllegalStateException("SHOWROOM_RELEASE_SOURCE_MISSING: source file is empty: " + adminUrl);
            }
            String name = path.substring(path.lastIndexOf('/') + 1);
            String mimeType = FileTypeUtils.getMineType(bytes, name);
            return new ResolvedBinarySource(assetId, assetType, mimeType, bytes, configId + ":" + path, null, null);
        } catch (Exception exception) {
            throw new IllegalStateException("SHOWROOM_RELEASE_SOURCE_MISSING: failed to read file " + adminUrl,
                    exception);
        }
    }
}
