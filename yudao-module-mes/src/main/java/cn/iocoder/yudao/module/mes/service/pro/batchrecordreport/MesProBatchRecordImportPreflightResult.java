package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import lombok.Builder;

import java.util.List;

@Builder
public record MesProBatchRecordImportPreflightResult(
        String routeKey,
        String batchRecordName,
        Long batchRecordDefinitionId,
        Long currentBatchRecordVersionId,
        String currentBatchRecordVersionNo,
        String currentBatchRecordVersionStatus,
        Boolean currentBatchRecordHasMainReports,
        Long currentRouteId,
        String currentRouteCode,
        String currentRouteName,
        Long currentRouteVersionId,
        String currentRouteVersionNo,
        Boolean currentRouteVersionActive,
        List<MesProBatchRecordImportRouteProductOption> routeProductOptions
) {
}
