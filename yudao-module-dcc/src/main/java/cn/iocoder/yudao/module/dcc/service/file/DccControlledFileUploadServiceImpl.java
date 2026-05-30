package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadPreviewReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFilePreviewKindEnum;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ONLYOFFICE_PREVIEW_CONFIG_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_DRAWING_PDF_FILE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SOURCE_FILE_TYPE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PURPOSE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED;

@Service
public class DccControlledFileUploadServiceImpl implements DccControlledFileUploadService {

    private static final String ORIGINAL_DIRECTORY = "dcc/original";

    @Resource
    private FileService fileService;
    @Resource
    private FileMapper fileMapper;
    @Resource
    private DccControlledPreviewWatermarkService watermarkService;
    @Resource
    private DccOnlyOfficePreviewProperties onlyOfficePreviewProperties;
    @Resource
    private DccOnlyOfficePreviewTokenService onlyOfficePreviewTokenService;

    @Override
    public DccControlledFileUploadRespVO uploadPreviewFile(Long userId, DccControlledFileUploadPreviewReqVO reqVO) throws Exception {
        MultipartFile file = validatePreviewFile(reqVO);
        byte[] content = IoUtil.readBytes(file.getInputStream());
        validatePreviewPurpose(reqVO.getPurpose(), file.getOriginalFilename(), content);
        String url = fileService.createFile(content, file.getOriginalFilename(), ORIGINAL_DIRECTORY, file.getContentType());
        FileDO storedFile = fileMapper.selectFirstOne(FileDO::getUrl, url);
        if (storedFile == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        DccControlledFileUploadRespVO respVO = new DccControlledFileUploadRespVO();
        respVO.setFileId(storedFile.getId());
        respVO.setFileName(storedFile.getName());
        respVO.setContentType(file.getContentType());
        DccControlledFilePreviewKindEnum previewKind =
                DccControlledFilePreviewKindEnum.resolve(storedFile.getName(), file.getContentType());
        respVO.setPreviewKind(previewKind.getCode());
        applyOfficePreview(storedFile, previewKind, respVO);
        respVO.setFileSize(file.getSize());
        respVO.setWatermark(watermarkService.build(userId, "preview", storedFile.getName()));
        return respVO;
    }

    @Override
    public DccControlledFileBinary readUploadPreviewOnlyOfficeFile(Long fileId, String token) throws Exception {
        requireOnlyOfficeConfigured();
        DccOnlyOfficePreviewTokenService.PreviewTokenPayload payload = onlyOfficePreviewTokenService.verify(token,
                DccOnlyOfficePreviewTokenService.RESOURCE_UPLOAD_PREVIEW, fileId);
        return executeInOnlyOfficeTokenTenant(payload.getTenantId(), () -> {
            FileDO storedFile = fileMapper.selectById(fileId);
            if (storedFile == null) {
                throw exception(CONTROLLED_FILE_NOT_EXISTS);
            }
            byte[] content = fileService.getFileContent(storedFile.getConfigId(), storedFile.getPath());
            return new DccControlledFileBinary(storedFile.getName(), storedFile.getType(), content, null);
        });
    }

    private MultipartFile validatePreviewFile(DccControlledFileUploadPreviewReqVO reqVO) {
        if (reqVO == null || reqVO.getFiles() == null || reqVO.getFiles().length != 1 || reqVO.getFiles()[0] == null
                || reqVO.getFiles()[0].isEmpty()) {
            throw exception(CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED);
        }
        MultipartFile file = reqVO.getFiles()[0];
        if (StrUtil.isBlank(file.getOriginalFilename())) {
            throw exception(CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED);
        }
        return file;
    }

    private void validatePreviewPurpose(String purpose, String fileName, byte[] content) {
        if (StrUtil.isBlank(purpose)) {
            return;
        }
        if (!DccControlledFileUploadTypePolicy.isSupportedPurpose(purpose)) {
            throw exception(CONTROLLED_FILE_UPLOAD_PURPOSE_INVALID);
        }
        if (DccControlledFileUploadTypePolicy.isSourcePurpose(purpose)
                && !DccControlledFileUploadTypePolicy.isAllowedEditableSourceName(fileName)) {
            throw exception(CONTROLLED_FILE_SOURCE_FILE_TYPE_INVALID);
        }
        if (DccControlledFileUploadTypePolicy.isDrawingPdfPurpose(purpose)
                && !DccControlledFileUploadTypePolicy.isRealPdfFile(fileName, content)) {
            throw exception(CONTROLLED_FILE_DRAWING_PDF_FILE_INVALID);
        }
    }

    private void applyOfficePreview(FileDO storedFile,
                                    DccControlledFilePreviewKindEnum previewKind,
                                    DccControlledFileUploadRespVO respVO) {
        if (previewKind != DccControlledFilePreviewKindEnum.OFFICE) {
            return;
        }
        if (!onlyOfficePreviewProperties.isConfigured()) {
            respVO.setPreviewUnavailableReason(buildOnlyOfficeMissingReason());
            return;
        }
        String token = onlyOfficePreviewTokenService.issue(
                DccOnlyOfficePreviewTokenService.RESOURCE_UPLOAD_PREVIEW, storedFile.getId());
        respVO.setOnlyofficeBaseUrl(trimTrailingSlash(onlyOfficePreviewProperties.getBaseUrl()));
        respVO.setOnlyofficeDocumentUrl(trimTrailingSlash(onlyOfficePreviewProperties.getPublicFileBaseUrl())
                + "/admin-api/dcc/controlled-files/upload-preview/" + storedFile.getId()
                + "/onlyoffice-file?token=" + token);
    }

    private void requireOnlyOfficeConfigured() {
        if (!onlyOfficePreviewProperties.isConfigured()) {
            throw exception(CONTROLLED_FILE_ONLYOFFICE_PREVIEW_CONFIG_MISSING,
                    onlyOfficePreviewProperties.missingReason());
        }
    }

    private <T> T executeInOnlyOfficeTokenTenant(Long tenantId, OnlyOfficeTenantSupplier<T> supplier) throws Exception {
        Long oldTenantId = TenantContextHolder.getTenantId();
        Boolean oldIgnore = TenantContextHolder.isIgnore();
        try {
            TenantContextHolder.setTenantId(tenantId);
            TenantContextHolder.setIgnore(false);
            return supplier.get();
        } finally {
            TenantContextHolder.setTenantId(oldTenantId);
            TenantContextHolder.setIgnore(oldIgnore);
        }
    }

    @FunctionalInterface
    private interface OnlyOfficeTenantSupplier<T> {
        T get() throws Exception;
    }

    private String buildOnlyOfficeMissingReason() {
        return "OnlyOffice preview config is missing: " + onlyOfficePreviewProperties.missingReason();
    }

    private String trimTrailingSlash(String value) {
        String normalized = StrUtil.trimToEmpty(value);
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
