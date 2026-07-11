package cn.iocoder.yudao.module.erp.job.finance;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.erp.enums.sync.ErpKingdeeSyncTriggerTypeEnum;
import cn.iocoder.yudao.module.erp.enums.sync.ErpKingdeeSyncTypeEnum;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongOpenApiClient;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongOpenApiProperties;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherConfigService;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherIntegrationService;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherProcessCommand;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSaveResult;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncCommand;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncContext;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncRuntimeService;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncTask;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FenbeitongVoucherPullJobTest {

    @Test
    void execute_shouldPullReimbursementsAndSaveDetailJsonInsideRuntimeWindow() {
        FenbeitongVoucherConfigService configService =
                mock(FenbeitongVoucherConfigService.class);
        FenbeitongOpenApiClient openApiClient =
                mock(FenbeitongOpenApiClient.class);
        FenbeitongVoucherIntegrationService integrationService =
                mock(FenbeitongVoucherIntegrationService.class);
        ErpKingdeeSyncRuntimeService runtimeService =
                mock(ErpKingdeeSyncRuntimeService.class);
        LocalDateTime windowStart = LocalDateTime.of(2026, 7, 11, 8, 0);
        LocalDateTime windowEnd = LocalDateTime.of(2026, 7, 11, 9, 0);
        FenbeitongOpenApiProperties properties = validOpenApiProperties();
        JsonNode listResponse = JsonUtils.parseTree("""
                {"code":"0","data":{"total_pages":1,"page_index":1,
                "reimbursements":[{"id":"REIMB-001"}]}}
                """);
        JsonNode detailResponse = JsonUtils.parseTree("""
                {"code":"0","data":{"reimb_id":"REIMB-001","total_amount":"228.00"}}
                """);
        FenbeitongVoucherProcessCommand command = validCommand();
        when(configService.buildOpenApiProperties()).thenReturn(properties);
        when(configService.buildReimbursementListRequest(windowStart, windowEnd, 1))
                .thenReturn(Map.of(
                        "apply_state", 4,
                        "complete_start_time", "2026-07-11 08:00:00",
                        "complete_end_time", "2026-07-11 09:00:00",
                        "page_index", 1,
                        "page_size", 20));
        when(openApiClient.queryReimbursementList(eq(properties), argThat(request ->
                Integer.valueOf(1).equals(request.get("page_index"))
                        && Integer.valueOf(20).equals(request.get("page_size")))))
                .thenReturn(listResponse);
        when(openApiClient.queryReimbursementDetail(properties,
                Map.of("reimb_code", "REIMB-001"))).thenReturn(detailResponse);
        when(configService.buildCommand(
                detailResponse.toString(), LocalDate.of(2026, 7, 11), 2026, 7))
                .thenReturn(command);
        when(integrationService.saveFixedJson(command))
                .thenReturn(ErpKingdeeVoucherSaveResult.builder()
                        .erpFid("88001").erpNumber("8").saved(true).build());
        when(runtimeService.executeSync(any(ErpKingdeeSyncCommand.class),
                any(ErpKingdeeSyncTask.class))).thenAnswer(invocation -> {
            ErpKingdeeSyncTask task = invocation.getArgument(1);
            return task.run(ErpKingdeeSyncContext.builder()
                    .syncType(ErpKingdeeSyncTypeEnum.FENBEITONG_REIMBURSEMENT_VOUCHER)
                    .triggerType(ErpKingdeeSyncTriggerTypeEnum.AUTO)
                    .windowStart(windowStart)
                    .windowEnd(windowEnd)
                    .build());
        });
        FenbeitongVoucherPullJob job = new FenbeitongVoucherPullJob(
                configService, openApiClient, integrationService, runtimeService);

        String output = job.execute("");

        assertThat(output).contains("created=1").contains("skipped=0")
                .contains("failed=0");
        ArgumentCaptor<ErpKingdeeSyncCommand> commandCaptor =
                ArgumentCaptor.forClass(ErpKingdeeSyncCommand.class);
        verify(runtimeService).executeSync(commandCaptor.capture(),
                any(ErpKingdeeSyncTask.class));
        assertEquals(ErpKingdeeSyncTypeEnum.FENBEITONG_REIMBURSEMENT_VOUCHER,
                commandCaptor.getValue().getSyncType());
        assertEquals(ErpKingdeeSyncTriggerTypeEnum.AUTO,
                commandCaptor.getValue().getTriggerType());
        assertNotNull(commandCaptor.getValue().getWindowEnd());
        verify(openApiClient).queryReimbursementDetail(properties,
                Map.of("reimb_code", "REIMB-001"));
        verify(integrationService).saveFixedJson(command);
    }

    @Test
    void execute_shouldRejectListItemWithoutReimbursementIdBeforeErpAccess() {
        FenbeitongVoucherConfigService configService =
                mock(FenbeitongVoucherConfigService.class);
        FenbeitongOpenApiClient openApiClient =
                mock(FenbeitongOpenApiClient.class);
        FenbeitongVoucherIntegrationService integrationService =
                mock(FenbeitongVoucherIntegrationService.class);
        ErpKingdeeSyncRuntimeService runtimeService =
                mock(ErpKingdeeSyncRuntimeService.class);
        LocalDateTime windowStart = LocalDateTime.of(2026, 7, 11, 8, 0);
        LocalDateTime windowEnd = LocalDateTime.of(2026, 7, 11, 9, 0);
        FenbeitongOpenApiProperties properties = validOpenApiProperties();
        when(configService.buildOpenApiProperties()).thenReturn(properties);
        when(configService.buildReimbursementListRequest(windowStart, windowEnd, 1))
                .thenReturn(Map.of(
                        "apply_state", 4,
                        "complete_start_time", "2026-07-11 08:00:00",
                        "complete_end_time", "2026-07-11 09:00:00",
                        "page_index", 1,
                        "page_size", 20));
        when(openApiClient.queryReimbursementList(eq(properties), any()))
                .thenReturn(JsonUtils.parseTree("""
                        {"code":"0","data":{"total_pages":1,
                        "reimbursements":[{"apply_reason":"missing id"}]}}
                        """));
        when(runtimeService.executeSync(any(ErpKingdeeSyncCommand.class),
                any(ErpKingdeeSyncTask.class))).thenAnswer(invocation -> {
            ErpKingdeeSyncTask task = invocation.getArgument(1);
            return task.run(ErpKingdeeSyncContext.builder()
                    .syncType(ErpKingdeeSyncTypeEnum.FENBEITONG_REIMBURSEMENT_VOUCHER)
                    .triggerType(ErpKingdeeSyncTriggerTypeEnum.AUTO)
                    .windowStart(windowStart)
                    .windowEnd(windowEnd)
                    .build());
        });
        FenbeitongVoucherPullJob job = new FenbeitongVoucherPullJob(
                configService, openApiClient, integrationService, runtimeService);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> job.execute(""));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.FENBEITONG_SOURCE_RESPONSE_INVALID.getCode());
        verify(openApiClient, never()).queryReimbursementDetail(eq(properties), any());
        verify(integrationService, never()).saveFixedJson(any());
    }

    private static FenbeitongOpenApiProperties validOpenApiProperties() {
        FenbeitongOpenApiProperties properties = new FenbeitongOpenApiProperties();
        properties.setBaseUrl("https://openapi.example.com");
        properties.setAccessToken("token-001");
        return properties;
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
