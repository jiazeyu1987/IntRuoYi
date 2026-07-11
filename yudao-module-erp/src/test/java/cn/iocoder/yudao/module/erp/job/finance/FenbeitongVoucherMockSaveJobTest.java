package cn.iocoder.yudao.module.erp.job.finance;

import cn.iocoder.yudao.module.erp.enums.sync.ErpKingdeeSyncTriggerTypeEnum;
import cn.iocoder.yudao.module.erp.enums.sync.ErpKingdeeSyncTypeEnum;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherConfigService;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherIntegrationService;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherProcessCommand;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSaveResult;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncCommand;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncContext;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncRunResult;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncRuntimeService;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncTask;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FenbeitongVoucherMockSaveJobTest {

    @Test
    void execute_shouldSaveConfiguredMockJsonInsideRuntimeWindow() {
        FenbeitongVoucherConfigService configService =
                mock(FenbeitongVoucherConfigService.class);
        FenbeitongVoucherIntegrationService integrationService =
                mock(FenbeitongVoucherIntegrationService.class);
        ErpKingdeeSyncRuntimeService runtimeService =
                mock(ErpKingdeeSyncRuntimeService.class);
        FenbeitongVoucherProcessCommand command = validCommand();
        LocalDateTime windowStart = LocalDateTime.of(2026, 7, 11, 8, 0);
        LocalDateTime windowEnd = LocalDateTime.of(2026, 7, 11, 9, 0);
        when(configService.buildMockCommand()).thenReturn(command);
        when(integrationService.saveFixedJson(command))
                .thenReturn(ErpKingdeeVoucherSaveResult.builder()
                        .erpFid("88001").erpNumber("8").saved(true).build());
        when(runtimeService.executeSync(any(ErpKingdeeSyncCommand.class),
                any(ErpKingdeeSyncTask.class))).thenAnswer(invocation -> {
            ErpKingdeeSyncTask task = invocation.getArgument(1);
            return task.run(ErpKingdeeSyncContext.builder()
                    .syncType(ErpKingdeeSyncTypeEnum.FENBEITONG_VOUCHER)
                    .triggerType(ErpKingdeeSyncTriggerTypeEnum.AUTO)
                    .windowStart(windowStart)
                    .windowEnd(windowEnd)
                    .build());
        });
        FenbeitongVoucherMockSaveJob job =
                new FenbeitongVoucherMockSaveJob(
                        configService, integrationService, runtimeService);

        String output = job.execute("");

        assertThat(output).contains("erpFid=88001").contains("erpNumber=8");
        ArgumentCaptor<ErpKingdeeSyncCommand> commandCaptor =
                ArgumentCaptor.forClass(ErpKingdeeSyncCommand.class);
        verify(runtimeService).executeSync(commandCaptor.capture(),
                any(ErpKingdeeSyncTask.class));
        assertEquals(ErpKingdeeSyncTypeEnum.FENBEITONG_VOUCHER,
                commandCaptor.getValue().getSyncType());
        assertEquals(ErpKingdeeSyncTriggerTypeEnum.AUTO,
                commandCaptor.getValue().getTriggerType());
        assertNotNull(commandCaptor.getValue().getWindowEnd());
        verify(configService).buildMockCommand();
        verify(integrationService).saveFixedJson(command);
    }

    @Test
    void execute_shouldExposeRuntimeFailure() {
        FenbeitongVoucherConfigService configService =
                mock(FenbeitongVoucherConfigService.class);
        FenbeitongVoucherIntegrationService integrationService =
                mock(FenbeitongVoucherIntegrationService.class);
        ErpKingdeeSyncRuntimeService runtimeService =
                mock(ErpKingdeeSyncRuntimeService.class);
        when(runtimeService.executeSync(any(ErpKingdeeSyncCommand.class),
                any(ErpKingdeeSyncTask.class)))
                .thenThrow(new IllegalStateException("mock voucher runtime failed"));
        FenbeitongVoucherMockSaveJob job =
                new FenbeitongVoucherMockSaveJob(
                        configService, integrationService, runtimeService);

        Assertions.assertThrows(IllegalStateException.class,
                () -> job.execute(""));
    }

    private static FenbeitongVoucherProcessCommand validCommand() {
        return new FenbeitongVoucherProcessCommand(
                "{\"code\":\"0\"}",
                LocalDate.of(2026, 7, 11),
                2026,
                7,
                "011",
                "PZZ8",
                "",
                "779869",
                Map.of("CNY", "PRE001"),
                Map.of("TRAVEL", "6601.09"),
                "FDETAILID__FFLEX5",
                "FDETAILID__FFLEX7",
                "1002.01",
                Map.of("FDETAILID__FF100009", "31050179420000002440"),
                "HLTX01_SYS",
                new BigDecimal("1.000000"),
                true,
                "2221.01.01.05");
    }

}
