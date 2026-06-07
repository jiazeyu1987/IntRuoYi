package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DccControlledFileMetadataUpdateReqVO {

    @NotNull(message = "productMasterId is required")
    private Long productMasterId;

    private String productName;

    @NotBlank(message = "fileName is required")
    private String fileName;

    private String productCode;

    @NotBlank(message = "fileNumber is required")
    private String fileNumber;

    @NotNull(message = "categoryId is required")
    private Long categoryId;

    @NotNull(message = "directoryId is required")
    private Long directoryId;

}
