package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class DccControlledFileUploadPreviewReqVO {

    @Schema(description = "Exactly one controlled file of any type", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "files is required")
    private MultipartFile[] files;

    @AssertTrue(message = "exactly one file is required")
    @JsonIgnore
    public boolean isSingleFile() {
        return files != null && files.length == 1 && files[0] != null && !files[0].isEmpty();
    }
}
