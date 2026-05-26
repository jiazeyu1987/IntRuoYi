package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class MesProBatchRecordExecutionFieldAuditSaveChangesReqVO {

    @NotNull(message = "executionId 不能为空")
    private Long executionId;

    @NotBlank(message = "idempotencyKey 不能为空")
    private String idempotencyKey;

    @NotBlank(message = "baseCellValuesHash 不能为空")
    private String baseCellValuesHash;

    @NotNull(message = "baseFieldAuditRevision 不能为空")
    private Long baseFieldAuditRevision;

    @NotBlank(message = "baseFieldAuditHeadHash 不能为空")
    private String baseFieldAuditHeadHash;

    @NotBlank(message = "reasonCategory 不能为空")
    private String reasonCategory;

    @NotBlank(message = "reasonText 不能为空")
    private String reasonText;

    @Valid
    @NotNull(message = "signature 不能为空")
    private Signature signature;

    @Valid
    @NotEmpty(message = "changes 不能为空")
    private List<Change> changes;

    @Data
    @Accessors(chain = true)
    public static class Signature {

        @NotBlank(message = "signature.password 不能为空")
        private String password;
    }

    @Data
    @Accessors(chain = true)
    public static class Change {

        @NotBlank(message = "fieldPath 不能为空")
        private String fieldPath;

        @NotBlank(message = "fieldKey 不能为空")
        private String fieldKey;

        @NotNull(message = "rowIndex 不能为空")
        private Integer rowIndex;

        @NotNull(message = "columnIndex 不能为空")
        private Integer columnIndex;

        @NotBlank(message = "valueType 不能为空")
        private String valueType;

        private Object newValueJson;

        @NotNull(message = "newValueDisplay 不能为空")
        private String newValueDisplay;

        private Object expectedOldValueJson;

        private String expectedOldValueHash;

        @JsonIgnore
        @AssertTrue(message = "newValueJson 与 valueType 不匹配")
        public boolean isNewValueJsonMatchesValueType() {
            if (valueType == null || valueType.isBlank()) {
                return true;
            }
            if ("NULL".equals(valueType)) {
                return newValueJson == null;
            }
            return newValueJson != null;
        }
    }
}
