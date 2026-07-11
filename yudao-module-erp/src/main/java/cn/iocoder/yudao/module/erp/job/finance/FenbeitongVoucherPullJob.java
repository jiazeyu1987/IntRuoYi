package cn.iocoder.yudao.module.erp.job.finance;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.framework.tenant.core.job.TenantJob;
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
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncRunResult;
import cn.iocoder.yudao.module.erp.service.sync.runtime.ErpKingdeeSyncRuntimeService;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_RESPONSE_INVALID;

@Component("fenbeitongVoucherPullJob")
@RequiredArgsConstructor
public class FenbeitongVoucherPullJob implements JobHandler {

    private final FenbeitongVoucherConfigService configService;
    private final FenbeitongOpenApiClient openApiClient;
    private final FenbeitongVoucherIntegrationService integrationService;
    private final ErpKingdeeSyncRuntimeService syncRuntimeService;

    @Override
    @TenantJob
    public String execute(String param) {
        LocalDateTime windowEnd = LocalDateTime.now();
        AtomicInteger createdCount = new AtomicInteger();
        AtomicInteger skippedCount = new AtomicInteger();
        syncRuntimeService.executeSync(ErpKingdeeSyncCommand.builder()
                .syncType(ErpKingdeeSyncTypeEnum.FENBEITONG_REIMBURSEMENT_VOUCHER)
                .triggerType(ErpKingdeeSyncTriggerTypeEnum.AUTO)
                .windowEnd(windowEnd)
                .build(), context -> pullAndSave(context, createdCount, skippedCount));
        return String.format("Fenbeitong reimbursement voucher pull: created=%d, skipped=%d, failed=0",
                createdCount.get(), skippedCount.get());
    }

    private ErpKingdeeSyncRunResult pullAndSave(ErpKingdeeSyncContext context,
                                                AtomicInteger createdCount,
                                                AtomicInteger skippedCount) {
        FenbeitongOpenApiProperties properties = configService.buildOpenApiProperties();
        int pageIndex = 1;
        while (true) {
            Map<String, Object> listRequest = configService.buildReimbursementListRequest(
                    context.getWindowStart(), context.getWindowEnd(), pageIndex);
            JsonNode listResponse = openApiClient.queryReimbursementList(
                    properties, listRequest);
            JsonNode data = requireObject(listResponse.path("data"),
                    "Fenbeitong reimbursement list data");
            JsonNode reimbursements = requireArray(data.path("reimbursements"),
                    "Fenbeitong reimbursement list data.reimbursements");
            for (JsonNode reimbursement : reimbursements) {
                String reimbursementCode = optionalText(reimbursement, "id");
                if (StrUtil.isBlank(reimbursementCode)) {
                    throw exception(FENBEITONG_SOURCE_RESPONSE_INVALID,
                            "Fenbeitong reimbursement list item missing id");
                }
                JsonNode detailResponse = openApiClient.queryReimbursementDetail(
                        properties, Map.of("reimb_code", reimbursementCode));
                LocalDate voucherDate = context.getWindowEnd().toLocalDate();
                FenbeitongVoucherProcessCommand command = configService.buildCommand(
                        detailResponse.toString(),
                        voucherDate,
                        voucherDate.getYear(),
                        voucherDate.getMonthValue());
                ErpKingdeeVoucherSaveResult result =
                        integrationService.saveFixedJson(command);
                if (result.isSaved()) {
                    createdCount.incrementAndGet();
                } else {
                    skippedCount.incrementAndGet();
                }
            }
            int totalPages = requirePositiveInt(data, "total_pages");
            if (pageIndex >= totalPages) {
                break;
            }
            pageIndex++;
        }
        return ErpKingdeeSyncRunResult.success(context.getWindowEnd(),
                createdCount.get(), 0, skippedCount.get(), 0);
    }

    private JsonNode requireObject(JsonNode node, String label) {
        if (!node.isObject()) {
            throw exception(FENBEITONG_SOURCE_RESPONSE_INVALID,
                    label + " is not an object");
        }
        return node;
    }

    private JsonNode requireArray(JsonNode node, String label) {
        if (!node.isArray()) {
            throw exception(FENBEITONG_SOURCE_RESPONSE_INVALID,
                    label + " is not an array");
        }
        return node;
    }

    private int requirePositiveInt(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        if (value == null || !value.canConvertToInt() || value.asInt() <= 0) {
            throw exception(FENBEITONG_SOURCE_RESPONSE_INVALID,
                    "Fenbeitong reimbursement list " + fieldName + " is invalid");
        }
        return value.asInt();
    }

    private String optionalText(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        return value == null || value.isNull() ? "" : StrUtil.trim(value.asText());
    }

}
