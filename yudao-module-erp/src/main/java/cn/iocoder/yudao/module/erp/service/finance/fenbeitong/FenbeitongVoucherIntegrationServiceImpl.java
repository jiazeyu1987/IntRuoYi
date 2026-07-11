package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherProcessDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFenbeitongVoucherProcessMapper;
import cn.iocoder.yudao.module.erp.service.config.ErpKingdeeConfigService;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherClient;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSavePayloadFactory;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSavePayloadFactory.VoucherDraft;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSavePayloadFactory.VoucherLine;
import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSaveResult;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_DUPLICATE;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_IDEMPOTENCY_CONFLICT;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_MAPPING_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_PROCESS_BLOCKED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_PROCESS_NOT_FOUND;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_RESPONSE_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_RESULT_UNKNOWN;

@Service
@Validated
@RequiredArgsConstructor
public class FenbeitongVoucherIntegrationServiceImpl implements FenbeitongVoucherIntegrationService {

    private static final String SOURCE_SYSTEM = "FENBEITONG";
    private static final String SOURCE_TYPE = "REIMBURSEMENT";
    private static final String STAGE_PREPARED = "PREPARED";
    private static final String STAGE_DUPLICATE_CHECK = "DUPLICATE_CHECK";
    private static final String STAGE_TEMPLATE_VIEW = "TEMPLATE_VIEW";
    private static final String STAGE_ERP_SAVE = "ERP_SAVE";
    private static final String STAGE_COMPLETED = "COMPLETED";

    private final ErpKingdeeVoucherClient voucherClient;
    private final ErpKingdeeConfigService configService;
    private final ErpFenbeitongVoucherProcessMapper processMapper;
    private final FenbeitongFixedJsonParser parser = new FenbeitongFixedJsonParser();

    @Override
    public FenbeitongVoucherPreview previewFixedJson(FenbeitongVoucherProcessCommand command) {
        PreparedVoucher prepared = prepareVoucher(command);
        Map<String, Object> payload;
        try {
            payload = ErpKingdeeVoucherSavePayloadFactory.build(prepared.draft());
        } catch (IllegalArgumentException ex) {
            throw mappingException(ex.getMessage());
        }
        return buildPreview(prepared, payload);
    }

    private PreparedVoucher prepareVoucher(FenbeitongVoucherProcessCommand command) {
        validateCommand(command);
        FenbeitongReimbursementDocument document =
                parser.parseReimbursementDetail(command.fixedJson());
        String currencyNumber = requiredMapping(
                command.currencyNumbers(), document.getCurrencyCode(), "currency");
        String marker = buildMarker(document.getReimbursementCode(),
                document.getReimbursementId());

        List<VoucherLine> lines = new ArrayList<>();
        BigDecimal deductibleTaxTotal = BigDecimal.ZERO;
        for (FenbeitongExpense expense : document.getExpenses()) {
            String accountNumber = requiredMapping(
                    command.categoryAccountNumbers(), expense.getCategoryCode(),
                    "expense category");
            List<FenbeitongCostAttribution> attributions = expense.getCostAttributions();
            if (attributions == null || attributions.isEmpty()) {
                throw mappingException("expense " + expense.getId()
                        + " has no cost attribution");
            }

            BigDecimal deductibleTax = deductibleTaxAmount(expense);
            if (deductibleTax.compareTo(expense.getAmount()) > 0) {
                throw mappingException("expense " + expense.getId()
                        + " deductible tax exceeds expense amount");
            }
            deductibleTaxTotal = deductibleTaxTotal.add(deductibleTax);

            if (command.splitDeductibleTax() && deductibleTax.signum() > 0) {
                if (attributions.size() != 1) {
                    throw mappingException("expense " + expense.getId()
                            + " has deductible tax and requires exactly one cost attribution");
                }
                requireText(command.taxAccountNumber(), "tax account number");
                FenbeitongCostAttribution attribution = attributions.get(0);
                Map<String, String> details = buildExpenseDetails(command, document, attribution);
                BigDecimal netAmount = expense.getAmount().subtract(deductibleTax);
                if (netAmount.signum() <= 0) {
                    throw mappingException("expense " + expense.getId()
                            + " net amount must be positive after deductible tax");
                }
                lines.add(debitLine(marker, accountNumber, details, currencyNumber,
                        command, netAmount));
                lines.add(debitLine(marker, command.taxAccountNumber(), details, currencyNumber,
                        command, deductibleTax));
                continue;
            }

            for (FenbeitongCostAttribution attribution : attributions) {
                lines.add(debitLine(marker, accountNumber,
                        buildExpenseDetails(command, document, attribution),
                        currencyNumber, command, attribution.getAmount()));
            }
        }

        lines.add(new VoucherLine(
                marker,
                command.creditAccountNumber(),
                command.creditDetailNumbers(),
                currencyNumber,
                command.exchangeRateTypeNumber(),
                command.exchangeRate(),
                document.getTotalAmount(),
                BigDecimal.ZERO,
                document.getTotalAmount()));

        VoucherDraft draft = new VoucherDraft(
                command.accountBookNumber(),
                command.voucherDate(),
                command.year(),
                command.period(),
                command.voucherGroupNumber(),
                command.voucherGroupNo(),
                "Z",
                List.copyOf(lines));
        return new PreparedVoucher(document, marker, draft, deductibleTaxTotal);
    }

    private FenbeitongVoucherPreview buildPreview(PreparedVoucher prepared,
                                                  Map<String, Object> payload) {
        String idempotencyKey = SOURCE_SYSTEM + ":" + SOURCE_TYPE + ":"
                + prepared.document().getReimbursementId();
        String contentHash = sha256Hex(JsonUtils.toJsonString(payload));
        return new FenbeitongVoucherPreview(
                prepared.document().getReimbursementId(),
                prepared.document().getReimbursementCode(),
                prepared.marker(),
                idempotencyKey,
                contentHash,
                prepared.document().getTotalAmount(),
                prepared.deductibleTaxTotal(),
                payload);
    }

    @Override
    public ErpKingdeeVoucherSaveResult saveFixedJson(FenbeitongVoucherProcessCommand command) {
        PreparedVoucher prepared = prepareVoucher(command);
        FenbeitongVoucherPreview preview = buildPreview(prepared,
                ErpKingdeeVoucherSavePayloadFactory.build(prepared.draft()));
        ErpFenbeitongVoucherProcessDO existing =
                processMapper.selectByIdempotencyKey(preview.idempotencyKey());
        if (existing != null) {
            return resolveExisting(preview, existing);
        }

        configService.assertExternalWriteEnabled();
        ErpKingdeeProperties properties = configService.getEffectiveProperties();
        ErpFenbeitongVoucherProcessDO process = insertProcessingClaim(preview);
        if (process.getProcessStatus() != ErpFenbeitongVoucherProcessDO.STATUS_PROCESSING) {
            return resolveExisting(preview, process);
        }

        JsonNode duplicateRows;
        try {
            duplicateRows = voucherClient.queryVouchers(properties,
                    buildDuplicateQuery(preview.marker()));
        } catch (ServiceException ex) {
            markFailure(process.getId(), STAGE_DUPLICATE_CHECK, ex);
            throw ex;
        }
        if (duplicateRows == null || !duplicateRows.isArray()) {
            ServiceException ex = exception(KINGDEE_VOUCHER_RESPONSE_INVALID,
                    "duplicate query result must be an array");
            markFailure(process.getId(), STAGE_DUPLICATE_CHECK, ex);
            throw ex;
        }
        if (!duplicateRows.isEmpty()) {
            ServiceException ex = exception(KINGDEE_VOUCHER_DUPLICATE, preview.marker());
            markFailure(process.getId(), STAGE_DUPLICATE_CHECK, ex);
            throw ex;
        }

        Map<String, Object> savePayload;
        try {
            JsonNode templateModel = voucherClient.viewVoucher(
                    properties, command.templateErpFid()).getModel();
            savePayload = ErpKingdeeVoucherSavePayloadFactory.build(
                    prepared.draft(), templateModel);
            ensureSavedPayloadMatchesClaim(preview, savePayload);
        } catch (ServiceException ex) {
            markFailure(process.getId(), STAGE_TEMPLATE_VIEW, ex);
            throw ex;
        } catch (IllegalArgumentException ex) {
            ServiceException serviceException = mappingException(ex.getMessage());
            markFailure(process.getId(), STAGE_TEMPLATE_VIEW, serviceException);
            throw serviceException;
        }

        try {
            ErpKingdeeVoucherSaveResult result =
                    voucherClient.saveVoucher(properties, savePayload);
            markSaved(process.getId(), result);
            return result;
        } catch (ServiceException ex) {
            if (Objects.equals(ex.getCode(), KINGDEE_VOUCHER_RESULT_UNKNOWN.getCode())
                    || Objects.equals(ex.getCode(), KINGDEE_VOUCHER_RESPONSE_INVALID.getCode())) {
                markResultUnknown(process.getId(), ex);
            } else {
                markFailure(process.getId(), STAGE_ERP_SAVE, ex);
            }
            throw ex;
        }
    }

    @Override
    public FenbeitongVoucherProcessRecord getProcessBySourceId(String sourceId) {
        requireText(sourceId, "source ID");
        ErpFenbeitongVoucherProcessDO process = processMapper.selectBySourceId(sourceId);
        if (process == null) {
            throw exception(KINGDEE_VOUCHER_PROCESS_NOT_FOUND, sourceId);
        }
        return new FenbeitongVoucherProcessRecord(
                process.getSourceSystem(),
                process.getSourceType(),
                process.getSourceId(),
                process.getSourceCode(),
                process.getIdempotencyKey(),
                process.getContentHash(),
                process.getProcessStatus(),
                process.getProcessStage(),
                process.getMarker(),
                process.getErpFid(),
                process.getErpNumber(),
                process.getErpDocumentStatus(),
                process.getErrorCode(),
                process.getErrorMessage(),
                process.getCreateTime(),
                process.getUpdateTime());
    }

    @Override
    public JsonNode viewErpVoucher(String erpFid) {
        requireText(erpFid, "ERP voucher FID");
        ErpKingdeeProperties properties = configService.getEffectiveProperties();
        return voucherClient.viewVoucher(properties, erpFid).getModel();
    }

    @Override
    public JsonNode queryErpVoucherBusinessInfo() {
        ErpKingdeeProperties properties = configService.getEffectiveProperties();
        return voucherClient.queryVoucherBusinessInfo(properties);
    }

    private ErpFenbeitongVoucherProcessDO insertProcessingClaim(
            FenbeitongVoucherPreview preview) {
        ErpFenbeitongVoucherProcessDO process = new ErpFenbeitongVoucherProcessDO();
        process.setSourceSystem(SOURCE_SYSTEM);
        process.setSourceType(SOURCE_TYPE);
        process.setSourceId(preview.sourceId());
        process.setSourceCode(preview.sourceCode());
        process.setIdempotencyKey(preview.idempotencyKey());
        process.setContentHash(preview.contentHash());
        process.setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_PROCESSING);
        process.setProcessStage(STAGE_PREPARED);
        process.setMarker(preview.marker());
        process.setErpDocumentStatus("Z");
        process.setVoucherPayload(JsonUtils.toJsonString(preview.payload()));
        try {
            processMapper.insert(process);
            return process;
        } catch (DuplicateKeyException ex) {
            ErpFenbeitongVoucherProcessDO concurrent =
                    processMapper.selectByIdempotencyKey(preview.idempotencyKey());
            if (concurrent == null) {
                throw ex;
            }
            return concurrent;
        }
    }

    private ErpKingdeeVoucherSaveResult resolveExisting(
            FenbeitongVoucherPreview preview,
            ErpFenbeitongVoucherProcessDO existing) {
        if (!preview.contentHash().equals(existing.getContentHash())) {
            throw exception(KINGDEE_VOUCHER_IDEMPOTENCY_CONFLICT,
                    preview.idempotencyKey());
        }
        if (Integer.valueOf(ErpFenbeitongVoucherProcessDO.STATUS_SAVED)
                .equals(existing.getProcessStatus())
                && StrUtil.isNotBlank(existing.getErpFid())
                && StrUtil.isNotBlank(existing.getErpNumber())) {
            return ErpKingdeeVoucherSaveResult.builder()
                    .erpFid(existing.getErpFid())
                    .erpNumber(existing.getErpNumber())
                    .saved(true)
                    .build();
        }
        throw exception(KINGDEE_VOUCHER_PROCESS_BLOCKED,
                preview.idempotencyKey() + " status=" + existing.getProcessStatus());
    }

    private void markSaved(Long processId, ErpKingdeeVoucherSaveResult result) {
        processMapper.updateById(new ErpFenbeitongVoucherProcessDO()
                .setId(processId)
                .setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_SAVED)
                .setProcessStage(STAGE_COMPLETED)
                .setErpFid(result.getErpFid())
                .setErpNumber(result.getErpNumber())
                .setErpDocumentStatus("Z")
                .setErrorCode(null)
                .setErrorMessage(null));
    }

    private void markFailure(Long processId, String stage, ServiceException ex) {
        processMapper.updateById(new ErpFenbeitongVoucherProcessDO()
                .setId(processId)
                .setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_FAILED)
                .setProcessStage(stage)
                .setErrorCode(ex.getCode())
                .setErrorMessage(limitError(ex.getMessage())));
    }

    private void markResultUnknown(Long processId, ServiceException ex) {
        processMapper.updateById(new ErpFenbeitongVoucherProcessDO()
                .setId(processId)
                .setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_RESULT_UNKNOWN)
                .setProcessStage(STAGE_ERP_SAVE)
                .setErrorCode(ex.getCode())
                .setErrorMessage(limitError(ex.getMessage())));
    }

    private String limitError(String message) {
        String normalized = StrUtil.blankToDefault(message, "unspecified error");
        return normalized.length() <= 512 ? normalized : normalized.substring(0, 512);
    }

    private void validateCommand(FenbeitongVoucherProcessCommand command) {
        if (command == null) {
            throw mappingException("process command is required");
        }
        requireText(command.fixedJson(), "fixed JSON");
        if (command.voucherDate() == null) {
            throw mappingException("voucher date is required");
        }
        if (command.year() <= 0) {
            throw mappingException("voucher year must be positive");
        }
        if (command.period() <= 0) {
            throw mappingException("voucher period must be positive");
        }
        requireText(command.accountBookNumber(), "account book number");
        requireText(command.voucherGroupNumber(), "voucher group number");
        requireMap(command.currencyNumbers(), "currency mappings");
        requireMap(command.categoryAccountNumbers(), "category account mappings");
        requireText(command.departmentDetailField(), "department detail field");
        requireText(command.creditAccountNumber(), "credit account number");
        requireMap(command.creditDetailNumbers(), "credit detail numbers");
        requireText(command.exchangeRateTypeNumber(), "exchange rate type number");
        if (command.exchangeRate() == null || command.exchangeRate().signum() <= 0) {
            throw mappingException("exchange rate must be positive");
        }
        if (command.splitDeductibleTax()) {
            requireText(command.taxAccountNumber(), "tax account number");
        }
        requireText(command.templateErpFid(), "ERP voucher template FID");
    }

    private void ensureSavedPayloadMatchesClaim(FenbeitongVoucherPreview preview,
                                                Map<String, Object> savePayload) {
        String previewBusinessHash = sha256Hex(JsonUtils.toJsonString(
                canonicalBusinessPayload(preview.payload())));
        String saveBusinessHash = sha256Hex(JsonUtils.toJsonString(
                canonicalBusinessPayload(savePayload)));
        if (!previewBusinessHash.equals(saveBusinessHash)) {
            throw mappingException("template-adjusted save payload changes claimed voucher business fields");
        }
    }

    private Map<String, Object> canonicalBusinessPayload(Map<String, Object> payload) {
        Map<String, Object> model = requirePayloadMap(payload.get("Model"), "save payload Model");
        Map<String, Object> canonicalModel = new LinkedHashMap<>();
        copyValue(model, canonicalModel, "FAccountBookID");
        copyValue(model, canonicalModel, "FDate");
        copyValue(model, canonicalModel, "FBUSDATE");
        copyValue(model, canonicalModel, "FYEAR");
        copyValue(model, canonicalModel, "FPERIOD");
        copyValue(model, canonicalModel, "FVOUCHERGROUPID");
        copyValue(model, canonicalModel, "FVOUCHERGROUPNO");
        copyValue(model, canonicalModel, "FDocumentStatus");

        Object entriesValue = model.get("FEntity");
        if (!(entriesValue instanceof List<?> entries)) {
            throw mappingException("save payload FEntity is required");
        }
        List<Map<String, Object>> canonicalEntries = new ArrayList<>();
        for (Object entryValue : entries) {
            Map<String, Object> entry = requirePayloadMap(entryValue, "save payload FEntity entry");
            Map<String, Object> canonicalEntry = new LinkedHashMap<>();
            copyValue(entry, canonicalEntry, "FEXPLANATION");
            copyValue(entry, canonicalEntry, "FACCOUNTID");
            copyValue(entry, canonicalEntry, "FDetailID");
            copyValue(entry, canonicalEntry, "FCURRENCYID");
            copyValue(entry, canonicalEntry, "FEXCHANGERATETYPE");
            copyValue(entry, canonicalEntry, "FEXCHANGERATE");
            copyValue(entry, canonicalEntry, "FAMOUNTFOR");
            copyValue(entry, canonicalEntry, "FDEBIT");
            copyValue(entry, canonicalEntry, "FCREDIT");
            copyValue(entry, canonicalEntry, "FDC");
            canonicalEntries.add(canonicalEntry);
        }
        canonicalModel.put("FEntity", canonicalEntries);
        return Map.of("Model", canonicalModel);
    }

    private Map<String, Object> requirePayloadMap(Object value, String label) {
        if (!(value instanceof Map<?, ?> source)) {
            throw mappingException(label + " is required");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        source.forEach((key, mapValue) -> result.put(String.valueOf(key), mapValue));
        return result;
    }

    private void copyValue(Map<String, Object> source,
                           Map<String, Object> target,
                           String key) {
        if (!source.containsKey(key)) {
            throw mappingException("save payload " + key + " is required");
        }
        target.put(key, source.get(key));
    }

    private Map<String, String> buildExpenseDetails(
            FenbeitongVoucherProcessCommand command,
            FenbeitongReimbursementDocument document,
            FenbeitongCostAttribution attribution) {
        requireText(attribution.getCode(), "cost attribution code");
        Map<String, String> details = new LinkedHashMap<>();
        details.put(command.departmentDetailField(), attribution.getCode());
        if (StrUtil.isNotBlank(command.employeeDetailField())) {
            requireText(document.getUser().getCode(), "employee code");
            details.put(command.employeeDetailField(), document.getUser().getCode());
        }
        return details;
    }

    private VoucherLine debitLine(String marker, String accountNumber,
                                  Map<String, String> details, String currencyNumber,
                                  FenbeitongVoucherProcessCommand command,
                                  BigDecimal amount) {
        return new VoucherLine(
                marker,
                accountNumber,
                details,
                currencyNumber,
                command.exchangeRateTypeNumber(),
                command.exchangeRate(),
                amount,
                amount,
                BigDecimal.ZERO);
    }

    private BigDecimal deductibleTaxAmount(FenbeitongExpense expense) {
        if (expense.getInvoices() == null) {
            return BigDecimal.ZERO;
        }
        return expense.getInvoices().stream()
                .map(FenbeitongInvoice::getDeductibleTaxAmount)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String requiredMapping(Map<String, String> mappings, String source,
                                   String mappingType) {
        String target = mappings.get(source);
        if (StrUtil.isBlank(target)) {
            throw mappingException(mappingType + " mapping is missing for " + source);
        }
        return target;
    }

    private Map<String, Object> buildDuplicateQuery(String marker) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("FieldKeys", "FVOUCHERID,FVOUCHERGROUPNO,FDocumentStatus");
        query.put("FilterString", "FEXPLANATION='" + marker + "'");
        query.put("OrderString", "FVOUCHERID DESC");
        query.put("StartRow", 0);
        query.put("Limit", 1);
        return query;
    }

    private String buildMarker(String reimbursementCode, String reimbursementId) {
        String safeCode = reimbursementCode.replaceAll("[^A-Za-z0-9_-]", "_");
        if (safeCode.length() > 32) {
            safeCode = safeCode.substring(0, 32);
        }
        return "FBT-" + safeCode + "-" + sha256Hex(reimbursementId).substring(0, 12);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private void requireText(String value, String label) {
        if (StrUtil.isBlank(value)) {
            throw mappingException(label + " is required");
        }
    }

    private void requireMap(Map<String, String> value, String label) {
        if (value == null || value.isEmpty()) {
            throw mappingException(label + " are required");
        }
    }

    private ServiceException mappingException(String message) {
        return exception(KINGDEE_VOUCHER_MAPPING_INVALID, message);
    }

    private record PreparedVoucher(
            FenbeitongReimbursementDocument document,
            String marker,
            VoucherDraft draft,
            BigDecimal deductibleTaxTotal) {
    }

}
