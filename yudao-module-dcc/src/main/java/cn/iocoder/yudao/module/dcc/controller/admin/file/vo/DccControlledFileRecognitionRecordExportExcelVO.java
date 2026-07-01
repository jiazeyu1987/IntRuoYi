package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRecognitionRecordDO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DccControlledFileRecognitionRecordExportExcelVO {

    private String directoryPath;
    private String fileName;
    private Long controlledFileId;
    private String status;
    private String productName;
    private String productCode;
    private String matchType;
    private String matchText;
    private String failureMessage;
    private String recognitionVersion;
    private Long batchTaskId;
    private Long recognizedBy;
    private LocalDateTime recognizedTime;

    public static DccControlledFileRecognitionRecordExportExcelVO from(DccControlledFileDO file,
                                                                       String directoryPath,
                                                                       DccControlledFileRecognitionRecordDO record) {
        return DccControlledFileRecognitionRecordExportExcelVO.builder()
                .directoryPath(directoryPath)
                .fileName(StrUtil.trim(file.getFileName()))
                .controlledFileId(file.getId())
                .status(record.getStatus())
                .productName(StrUtil.trim(record.getRecognizedProductName()))
                .productCode(StrUtil.trim(record.getRecognizedProductCode()))
                .matchType(record.getMatchType())
                .matchText(record.getMatchText())
                .failureMessage(record.getFailureMessage())
                .recognitionVersion(record.getRecognitionVersion())
                .batchTaskId(record.getBatchTaskId())
                .recognizedBy(record.getRecognizedBy())
                .recognizedTime(record.getRecognizedTime())
                .build();
    }
}
