package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class DccControlledFileUploadPreviewReqVO {

    @Schema(description = "Exactly one controlled source file or drawing PDF", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "files is required")
    private MultipartFile[] files;

    @Schema(description = "Upload purpose for controlled source validation: SOURCE or DRAWING_PDF",
            example = "SOURCE")
    private String purpose;

    @AssertTrue(message = "exactly one file is required")
    @JsonIgnore
    public boolean isSingleFile() {
        return files != null && files.length == 1 && files[0] != null && !files[0].isEmpty();
    }
}
