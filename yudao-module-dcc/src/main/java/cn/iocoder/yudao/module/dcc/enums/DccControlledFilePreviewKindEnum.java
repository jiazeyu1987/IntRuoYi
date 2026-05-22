package cn.iocoder.yudao.module.dcc.enums;

import cn.hutool.core.util.StrUtil;

public enum DccControlledFilePreviewKindEnum {

    PDF("PDF"),
    IMAGE("IMAGE"),
    TEXT("TEXT"),
    OFFICE("OFFICE"),
    DOWNLOAD_ONLY("DOWNLOAD_ONLY");

    private final String code;

    DccControlledFilePreviewKindEnum(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static DccControlledFilePreviewKindEnum resolve(String fileName, String contentType) {
        String normalizedFileName = StrUtil.nullToEmpty(fileName).toLowerCase();
        String normalizedContentType = StrUtil.nullToEmpty(contentType).toLowerCase();
        if (normalizedContentType.equals("application/pdf") || normalizedFileName.endsWith(".pdf")) {
            return PDF;
        }
        if (normalizedContentType.startsWith("image/") || normalizedFileName.matches(".*\\.(png|jpg|jpeg|gif|webp|bmp|tif|tiff)$")) {
            return IMAGE;
        }
        if (normalizedContentType.startsWith("text/")
                || normalizedFileName.matches(".*\\.(txt|csv|md|json|xml|log|yaml|yml)$")) {
            return TEXT;
        }
        if (normalizedFileName.matches(".*\\.(doc|docx|xls|xlsx|ppt|pptx|odt|ods|odp)$")
                || normalizedContentType.contains("officedocument")
                || normalizedContentType.contains("msword")
                || normalizedContentType.contains("ms-excel")
                || normalizedContentType.contains("ms-powerpoint")
                || normalizedContentType.contains("opendocument")) {
            return OFFICE;
        }
        return DOWNLOAD_ONLY;
    }
}
