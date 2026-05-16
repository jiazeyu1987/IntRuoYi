package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import lombok.Data;

import java.util.List;

@Data
public class ThirdPartyFeedbackImportResult {

    private Integer sheetCount;

    private Integer importedCount;

    private Integer submittedCount;

    private List<String> feedbackCodes;
}
