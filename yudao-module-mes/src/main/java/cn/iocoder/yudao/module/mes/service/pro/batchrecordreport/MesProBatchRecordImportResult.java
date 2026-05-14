package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import lombok.Builder;

import java.util.List;

@Builder
public record MesProBatchRecordImportResult(
        int importedCount,
        int createdCount,
        int updatedCount,
        List<MesProBatchRecordReportView> reports
) {
}
