package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class DccControlledFileSubmitReqVO {

    @NotNull(message = "categoryId is required")
    private Long categoryId;

    @NotNull(message = "originalFileId is required")
    private Long originalFileId;

    private Long sourceFileId;

    private String sourceFileName;

    private Long drawingPdfFileId;

    private String productCode;

    private Boolean needTraining;

    private String processType;

    private List<Long> selectedSignoffUserIds;

    @NotBlank(message = "fileName is required")
    private String fileName;

    @NotBlank(message = "fileNumber is required")
    private String fileNumber;

    @NotNull(message = "directoryId is required")
    private Long directoryId;

    @NotBlank(message = "versionNo is required")
    private String versionNo;

    @NotNull(message = "effectiveDate is required")
    private LocalDate effectiveDate;

    private String remark;
}
