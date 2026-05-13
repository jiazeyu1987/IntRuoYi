package cn.iocoder.yudao.module.dcc.service.file;

public record DccControlledFileBinary(String fileName, String contentType, byte[] bytes) {
}
