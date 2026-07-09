package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import java.util.List;

public interface MesProBatchRecordRouteGenerationService {

    void validateUploadedWordRoute(List<MesProBatchRecordParsedTable> parsedTables);

    MesProBatchRecordRouteGenerationResult generateForUploadedWord(String batchRecordName,
                                                                   List<MesProBatchRecordParsedTable> parsedTables,
                                                                   List<MesProBatchRecordReportView> reports,
                                                                   List<String> productNames);

    MesProBatchRecordRouteGenerationResult generateForUploadedWord(String batchRecordName,
                                                                   List<MesProBatchRecordParsedTable> parsedTables,
                                                                   List<MesProBatchRecordReportView> reports,
                                                                   List<String> productNames,
                                                                   Long batchRecordDefinitionId,
                                                                   Long batchRecordVersionId);
}
