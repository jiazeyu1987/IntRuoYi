package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;

@Data
public class DccControlledFileUploadRespVO {

    private Long fileId;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private DccControlledPreviewWatermarkRespVO watermark;
}
