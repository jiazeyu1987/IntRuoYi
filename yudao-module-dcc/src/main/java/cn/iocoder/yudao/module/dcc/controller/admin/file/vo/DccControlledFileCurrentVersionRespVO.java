package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "DCC current controlled file version by file number")
public class DccControlledFileCurrentVersionRespVO {

    @Schema(description = "Normalized file number used for lookup")
    private String fileNumber;

    @Schema(description = "Whether one current active version was found")
    private Boolean matched;

    @Schema(description = "Current controlled file id")
    private Long currentControlledFileId;

    @Schema(description = "Controlled file master id")
    private Long masterId;

    @Schema(description = "File name")
    private String fileName;

    @Schema(description = "Current version number")
    private String currentVersionNo;

    @Schema(description = "Current controlled file status")
    private String status;

    @Schema(description = "Category id")
    private Long categoryId;

    @Schema(description = "Directory id")
    private Long directoryId;

    @Schema(description = "Original editable file id from the current version")
    private Long originalFileId;

    @Schema(description = "Current source file id")
    private Long sourceFileId;

    @Schema(description = "Published PDF file id")
    private Long publishedFileId;

    @Schema(description = "Stamped PDF file id")
    private Long stampedFileId;

    @Schema(description = "Product master id")
    private Long productMasterId;

    @Schema(description = "DCC product code")
    private String productCode;

    @Schema(description = "Product name")
    private String productName;

    @Schema(description = "Whether the same version chain has an unfinished workflow")
    private Boolean modifying;
}
