package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherConfigDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFenbeitongVoucherConfigMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_CONFIG_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FENBEITONG_SOURCE_TOKEN_MISSING;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_CONFIG_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.KINGDEE_VOUCHER_CONFIG_MISSING;

@Service
@Validated
public class FenbeitongVoucherConfigServiceImpl
        implements FenbeitongVoucherConfigService {

    private static final DateTimeFormatter FENBEITONG_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static final String CONFIG_KEY =
            "yudao.erp.fenbeitong-voucher.config";
    @Resource
    private ErpFenbeitongVoucherConfigMapper voucherConfigMapper;

    @Override
    public FenbeitongVoucherConfigRespVO getConfig() {
        return loadConfig(true);
    }

    private FenbeitongVoucherConfigRespVO loadConfig(boolean maskAccessToken) {
        ErpFenbeitongVoucherConfigDO config =
                voucherConfigMapper.selectByConfigKey(CONFIG_KEY);
        if (config == null || StrUtil.isBlank(config.getConfigJson())) {
            throw exception(KINGDEE_VOUCHER_CONFIG_MISSING, CONFIG_KEY);
        }
        FenbeitongVoucherConfigRespVO response =
                JsonUtils.parseObjectQuietly(
                        config.getConfigJson(),
                        FenbeitongVoucherConfigRespVO.class);
        if (response == null) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "配置不是合法 JSON");
        }
        validateConfig(response);
        if (maskAccessToken) {
            response.setFenbeitongAccessToken(null);
        }
        return response;
    }

    @Override
    public void saveConfig(FenbeitongVoucherConfigSaveReqVO request) {
        validateConfig(request);

        ErpFenbeitongVoucherConfigDO existingConfig =
                voucherConfigMapper.selectByConfigKey(CONFIG_KEY);
        preserveExistingAccessToken(request, existingConfig);
        String value = JsonUtils.toJsonString(request);
        if (existingConfig == null) {
            ErpFenbeitongVoucherConfigDO config =
                    new ErpFenbeitongVoucherConfigDO();
            config.setConfigKey(CONFIG_KEY);
            config.setConfigJson(value);
            voucherConfigMapper.insert(config);
        } else {
            existingConfig.setConfigJson(value);
            voucherConfigMapper.updateById(existingConfig);
        }
    }

    private void preserveExistingAccessToken(
            FenbeitongVoucherConfigSaveReqVO request,
            ErpFenbeitongVoucherConfigDO existingConfig) {
        if (existingConfig == null
                || StrUtil.isNotBlank(request.getFenbeitongAccessToken())) {
            return;
        }
        FenbeitongVoucherConfigRespVO existing =
                JsonUtils.parseObjectQuietly(
                        existingConfig.getConfigJson(),
                        FenbeitongVoucherConfigRespVO.class);
        if (existing == null) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "配置不是合法 JSON");
        }
        if (StrUtil.isNotBlank(existing.getFenbeitongAccessToken())) {
            request.setFenbeitongAccessToken(
                    StrUtil.trim(existing.getFenbeitongAccessToken()));
        }
    }

    @Override
    public FenbeitongVoucherProcessCommand buildCommand(
            String fixedJson, LocalDate voucherDate, int year, int period) {
        FenbeitongVoucherConfigRespVO config = getConfig();
        return new FenbeitongVoucherProcessCommand(
                fixedJson,
                voucherDate,
                year,
                period,
                config.getAccountBookNumber(),
                config.getVoucherGroupNumber(),
                config.getVoucherGroupNo(),
                config.getTemplateErpFid(),
                Map.copyOf(config.getCurrencyNumbers()),
                Map.copyOf(config.getCategoryAccountNumbers()),
                config.getDepartmentDetailField(),
                config.getEmployeeDetailField(),
                config.getCreditAccountNumber(),
                Map.copyOf(config.getCreditDetailNumbers()),
                config.getExchangeRateTypeNumber(),
                config.getExchangeRate(),
                Boolean.TRUE.equals(config.getSplitDeductibleTax()),
                config.getTaxAccountNumber());
    }

    @Override
    public FenbeitongVoucherProcessCommand buildMockCommand() {
        FenbeitongVoucherConfigRespVO config = getConfig();
        requireText(config.getMockFixedJson(), "模拟分贝通固定 JSON");
        if (config.getMockVoucherDate() == null) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "模拟凭证日期不能为空");
        }
        if (config.getMockYear() == null || config.getMockYear() <= 0) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "模拟会计年度必须大于 0");
        }
        if (config.getMockPeriod() == null || config.getMockPeriod() <= 0) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "模拟会计期间必须大于 0");
        }
        return buildCommand(
                config.getMockFixedJson(),
                config.getMockVoucherDate(),
                config.getMockYear(),
                config.getMockPeriod());
    }

    @Override
    public FenbeitongOpenApiProperties buildOpenApiProperties() {
        FenbeitongVoucherConfigRespVO config = loadConfig(false);
        if (StrUtil.isBlank(config.getFenbeitongBaseUrl())) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID,
                    "fenbeitongBaseUrl is required");
        }
        if (StrUtil.isBlank(config.getFenbeitongAccessToken())) {
            throw exception(FENBEITONG_SOURCE_TOKEN_MISSING,
                    "access-token is required");
        }
        FenbeitongOpenApiProperties properties = new FenbeitongOpenApiProperties();
        properties.setBaseUrl(StrUtil.trim(config.getFenbeitongBaseUrl()));
        properties.setAccessToken(StrUtil.trim(config.getFenbeitongAccessToken()));
        return properties;
    }

    @Override
    public Map<String, Object> buildReimbursementListRequest(
            LocalDateTime windowStart, LocalDateTime windowEnd, int pageIndex) {
        FenbeitongVoucherConfigRespVO config = getConfig();
        if (windowStart == null || windowEnd == null
                || windowEnd.isBefore(windowStart)) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID,
                    "reimbursement pull window is invalid");
        }
        if (pageIndex <= 0) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID,
                    "page_index must be greater than 0");
        }
        Integer applyState = config.getFenbeitongReimbursementApplyState();
        if (applyState == null) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID,
                    "fenbeitongReimbursementApplyState is required");
        }
        Integer pageSize = config.getFenbeitongReimbursementPageSize();
        if (pageSize == null || pageSize <= 0 || pageSize > 20) {
            throw exception(FENBEITONG_SOURCE_CONFIG_INVALID,
                    "fenbeitongReimbursementPageSize must be between 1 and 20");
        }
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("apply_state", applyState);
        request.put("complete_start_time",
                FENBEITONG_DATE_TIME_FORMATTER.format(windowStart));
        request.put("complete_end_time",
                FENBEITONG_DATE_TIME_FORMATTER.format(windowEnd));
        request.put("page_index", pageIndex);
        request.put("page_size", pageSize);
        return request;
    }

    private void validateConfig(FenbeitongVoucherConfigSaveReqVO config) {
        if (config == null) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "配置不能为空");
        }
        requireText(config.getAccountBookNumber(), "账簿编码");
        requireText(config.getVoucherGroupNumber(), "凭证字编码");
        requireText(config.getTemplateErpFid(), "金蝶凭证模板 FID");
        requireMap(config.getCurrencyNumbers(), "币种映射");
        requireMap(config.getCategoryAccountNumbers(), "费用类别科目映射");
        requireText(config.getDepartmentDetailField(), "部门核算维度字段");
        requireText(config.getCreditAccountNumber(), "贷方科目编码");
        requireMap(config.getCreditDetailNumbers(), "贷方科目核算维度");
        requireText(config.getExchangeRateTypeNumber(), "汇率类型编码");
        BigDecimal exchangeRate = config.getExchangeRate();
        if (exchangeRate == null || exchangeRate.signum() <= 0) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "汇率必须大于 0");
        }
        if (config.getSplitDeductibleTax() == null) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    "是否拆分可抵扣进项税不能为空");
        }
        if (Boolean.TRUE.equals(config.getSplitDeductibleTax())) {
            requireText(config.getTaxAccountNumber(), "进项税科目编码");
        }
    }

    private void requireText(String value, String fieldName) {
        if (StrUtil.isBlank(value)) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    fieldName + "不能为空");
        }
    }

    private void requireMap(Map<String, String> values, String fieldName) {
        if (values == null || values.isEmpty()) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    fieldName + "不能为空");
        }
        boolean invalidEntry = values.entrySet().stream()
                .anyMatch(entry -> StrUtil.isBlank(entry.getKey())
                        || StrUtil.isBlank(entry.getValue()));
        if (invalidEntry) {
            throw exception(KINGDEE_VOUCHER_CONFIG_INVALID,
                    fieldName + "不能包含空键或空值");
        }
    }

}
