package cn.iocoder.yudao.module.erp.job.finance;

import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.framework.tenant.core.job.TenantJob;
import cn.iocoder.yudao.module.erp.enums.sync.ErpKingdeeSyncTriggerTypeEnum;
import cn.iocoder.yudao.module.erp.enums.sync.ErpKingdeeSyncTypeEnum;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherConfigService;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherIntegrationService;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSaveResult;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncCommand;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncRunResult;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncRuntimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

@Component("fenbeitongVoucherMockSaveJob")
@RequiredArgsConstructor
public class FenbeitongVoucherMockSaveJob implements JobHandler {

    private final FenbeitongVoucherConfigService configService;
    private final FenbeitongVoucherIntegrationService integrationService;
    private final ErpKingdeeSyncRuntimeService syncRuntimeService;

    @Override
    @TenantJob
    public String execute(String param) {
        LocalDateTime windowEnd = LocalDateTime.now();
        AtomicReference<ErpKingdeeVoucherSaveResult> resultReference =
                new AtomicReference<>();
        syncRuntimeService.executeSync(ErpKingdeeSyncCommand.builder()
                .syncType(ErpKingdeeSyncTypeEnum.FENBEITONG_VOUCHER)
                .triggerType(ErpKingdeeSyncTriggerTypeEnum.AUTO)
                .windowEnd(windowEnd)
                .build(), context -> {
            ErpKingdeeVoucherSaveResult result = integrationService.saveFixedJson(
                    configService.buildMockCommand());
            resultReference.set(result);
            return ErpKingdeeSyncRunResult.success(context.getWindowEnd(),
                    result.isSaved() ? 1 : 0, 0, 0, 0);
        });
        ErpKingdeeVoucherSaveResult result = resultReference.get();
        return String.format("Fenbeitong mock voucher save: erpFid=%s, erpNumber=%s",
                result.getErpFid(), result.getErpNumber());
    }

}
