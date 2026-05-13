package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class DccControlledFileSubmitReqVO {

    @NotNull(message = "文件类别不能为空")
    private Long categoryId;

    @NotNull(message = "原始文件不能为空")
    private Long originalFileId;

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "版本号不能为空")
    private String versionNo;

    @NotNull(message = "生效日期不能为空")
    private LocalDate effectiveDate;

    private String remark;
}
