package cn.iocoder.yudao.module.dcc.service.download;

public record DccDownloadEncryptionRequest(
        Long tenantId,
        Long userId,
        Long controlledFileId,
        String fileVersionNo,
        Long sourceFileId,
        Long sourceConfigId,
        String sourcePath,
        String sourceFileName,
        String sourceContentType
) {
}
