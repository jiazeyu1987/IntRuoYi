package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import lombok.Builder;

@Builder
public record MesProBatchRecordRouteGenerationResult(
        Long routeId,
        String routeCode,
        String routeName,
        Integer routeProcessCount,
        Integer batchRecordRouteBindingCount
) {
}
