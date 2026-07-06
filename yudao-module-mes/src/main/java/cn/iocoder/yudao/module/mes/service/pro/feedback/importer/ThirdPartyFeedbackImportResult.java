package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import lombok.Data;

import java.util.List;

@Data
public class ThirdPartyFeedbackImportResult {

    private Integer sheetCount;

    private Integer importedCount;

    private Integer pendingCount;

    private Integer submittedCount;

    private Integer skippedRows;

    private List<String> feedbackCodes;

    private List<Long> importRecordIds;
}
