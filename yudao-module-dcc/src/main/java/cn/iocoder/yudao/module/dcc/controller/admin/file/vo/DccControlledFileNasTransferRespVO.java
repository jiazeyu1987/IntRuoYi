package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class DccControlledFileNasTransferRespVO {

    private Integer createdDirectoryCount = 0;
    private Integer reusedDirectoryCount = 0;
    private Integer createdCategoryCount = 0;
    private Integer reusedCategoryCount = 0;
    private Integer createdFileCount = 0;
    private Integer failedFileCount = 0;
    private Integer skippedPreviewOnlyCount = 0;
    private String failureReportPath;
    private String failureReportGeneratedAt;
    private String failureReportError;
    private List<FailureItem> failures = new ArrayList<>();

    @Data
    public static class FailureItem {
        private String nasPath;
        private String stage;
        private String reason;
    }
}
