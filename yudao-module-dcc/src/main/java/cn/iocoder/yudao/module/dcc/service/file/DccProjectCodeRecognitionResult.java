package cn.iocoder.yudao.module.dcc.service.file;

public record DccProjectCodeRecognitionResult(Long projectCodeId,
                                              DccProjectCodeRecognitionMatchType matchType,
                                              String matchText) {
}
