package cn.iocoder.yudao.module.dcc.service.file;

public record DccProductNameRecognitionCommand(Long controlledFileId,
                                               Long sourceFileId,
                                               String sourceFileName,
                                               String contentType,
                                               byte[] sourceContent) {
}
