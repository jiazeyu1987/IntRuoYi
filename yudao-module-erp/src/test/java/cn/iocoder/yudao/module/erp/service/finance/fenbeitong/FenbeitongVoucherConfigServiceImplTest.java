package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherConfigDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFenbeitongVoucherConfigMapper;
import cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FenbeitongVoucherConfigServiceImplTest {

    @Mock
    private ErpFenbeitongVoucherConfigMapper voucherConfigMapper;

    @InjectMocks
    private FenbeitongVoucherConfigServiceImpl voucherConfigService;

    @Test
    void getConfig_rejectsMissingConfiguration() {
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(null);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> voucherConfigService.getConfig());

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_CONFIG_MISSING.getCode());
    }

    @Test
    void saveConfig_persistsConfigurationLargerThanInfraConfigLimit() {
        FenbeitongVoucherConfigSaveReqVO request = validConfig();
        Map<String, String> categoryMappings = new LinkedHashMap<>();
        for (int index = 0; index < 20; index++) {
            categoryMappings.put("CATEGORY_" + index, "6601." + index);
        }
        request.setCategoryAccountNumbers(categoryMappings);
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(null);

        voucherConfigService.saveConfig(request);

        ArgumentCaptor<ErpFenbeitongVoucherConfigDO> captor =
                ArgumentCaptor.forClass(ErpFenbeitongVoucherConfigDO.class);
        verify(voucherConfigMapper).insert(captor.capture());
        assertThat(captor.getValue().getConfigKey())
                .isEqualTo(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        assertThat(captor.getValue().getConfigJson()).hasSizeGreaterThan(500);
        assertThat(captor.getValue().getConfigJson())
                .contains("\"accountBookNumber\":\"011\"")
                .contains("\"CATEGORY_19\":\"6601.19\"");
    }

    @Test
    void getConfig_masksFenbeitongAccessTokenInAdminResponse() {
        FenbeitongVoucherConfigSaveReqVO config = validConfig();
        config.setFenbeitongBaseUrl("https://openapi.example.com");
        config.setFenbeitongAccessToken("token-001");
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(config));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        var response = voucherConfigService.getConfig();

        assertThat(response.getFenbeitongBaseUrl())
                .isEqualTo("https://openapi.example.com");
        assertThat(response.getFenbeitongAccessToken()).isNull();
    }

    @Test
    void saveConfig_preservesExistingFenbeitongAccessTokenWhenRequestOmitsToken() {
        FenbeitongVoucherConfigSaveReqVO savedConfig = validConfig();
        savedConfig.setFenbeitongBaseUrl("https://openapi.example.com");
        savedConfig.setFenbeitongAccessToken("token-001");
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setId(100L);
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(savedConfig));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        FenbeitongVoucherConfigSaveReqVO request = validConfig();
        request.setFenbeitongBaseUrl("https://openapi.example.com");
        request.setFenbeitongAccessToken("");

        voucherConfigService.saveConfig(request);

        ArgumentCaptor<ErpFenbeitongVoucherConfigDO> captor =
                ArgumentCaptor.forClass(ErpFenbeitongVoucherConfigDO.class);
        verify(voucherConfigMapper).updateById(captor.capture());
        assertThat(captor.getValue().getConfigJson())
                .contains("\"fenbeitongAccessToken\":\"token-001\"");
    }

    @Test
    void buildOpenApiProperties_usesSavedTokenNotMaskedAdminResponse() {
        FenbeitongVoucherConfigSaveReqVO config = validConfig();
        config.setFenbeitongBaseUrl("https://openapi.example.com");
        config.setFenbeitongAccessToken("token-001");
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(config));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        FenbeitongOpenApiProperties properties =
                voucherConfigService.buildOpenApiProperties();

        assertThat(properties.getBaseUrl()).isEqualTo("https://openapi.example.com");
        assertThat(properties.getAccessToken()).isEqualTo("token-001");
    }

    @Test
    void buildCommand_usesSavedConfigurationWithoutDefaults() {
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(validConfig()));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        FenbeitongVoucherProcessCommand command = voucherConfigService.buildCommand(
                "{\"code\":\"0\"}",
                LocalDate.of(2026, 1, 23),
                2026,
                1);

        assertThat(command.accountBookNumber()).isEqualTo("011");
        assertThat(command.voucherGroupNumber()).isEqualTo("PZZ8");
        assertThat(command.templateErpFid()).isEqualTo("779869");
        assertThat(command.currencyNumbers()).containsEntry("CNY", "PRE001");
        assertThat(command.categoryAccountNumbers())
                .containsEntry("TRAVEL", "6601.09");
        assertThat(command.creditDetailNumbers())
                .containsEntry("FDETAILID__FF100009", "31050179420000002440");
        assertThat(command.splitDeductibleTax()).isTrue();
    }

    @Test
    void buildMockCommand_usesConfiguredMockSourceAndPeriod() {
        FenbeitongVoucherConfigSaveReqVO config = validConfig();
        config.setMockFixedJson("{\"code\":\"0\",\"data\":{\"reimb_id\":\"MOCK-001\"}}");
        config.setMockVoucherDate(LocalDate.of(2026, 7, 11));
        config.setMockYear(2026);
        config.setMockPeriod(7);
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(config));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        FenbeitongVoucherProcessCommand command =
                voucherConfigService.buildMockCommand();

        assertThat(command.fixedJson()).isEqualTo(config.getMockFixedJson());
        assertThat(command.voucherDate()).isEqualTo(LocalDate.of(2026, 7, 11));
        assertThat(command.year()).isEqualTo(2026);
        assertThat(command.period()).isEqualTo(7);
        assertThat(command.accountBookNumber()).isEqualTo("011");
        assertThat(command.voucherGroupNumber()).isEqualTo("PZZ8");
    }

    @Test
    void buildMockCommand_rejectsMissingMockSourceBeforeErpAccess() {
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(validConfig()));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> voucherConfigService.buildMockCommand());

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_CONFIG_INVALID.getCode());
        assertThat(exception.getMessage()).contains("模拟分贝通固定 JSON");
    }

    @Test
    void buildOpenApiProperties_rejectsMissingAccessTokenBeforeHttp() {
        FenbeitongVoucherConfigSaveReqVO config = validConfig();
        config.setFenbeitongBaseUrl("https://openapi.example.com");
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(config));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> voucherConfigService.buildOpenApiProperties());

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.FENBEITONG_SOURCE_TOKEN_MISSING.getCode());
    }

    @Test
    void buildReimbursementListRequest_usesWindowAndConfiguredState() {
        FenbeitongVoucherConfigSaveReqVO config = validConfig();
        config.setFenbeitongReimbursementApplyState(4);
        config.setFenbeitongReimbursementPageSize(20);
        ErpFenbeitongVoucherConfigDO configDO =
                new ErpFenbeitongVoucherConfigDO();
        configDO.setConfigKey(FenbeitongVoucherConfigServiceImpl.CONFIG_KEY);
        configDO.setConfigJson(cn.iocoder.yudao.framework.common.util.json.JsonUtils
                .toJsonString(config));
        when(voucherConfigMapper.selectByConfigKey(
                FenbeitongVoucherConfigServiceImpl.CONFIG_KEY))
                .thenReturn(configDO);

        Map<String, Object> request = voucherConfigService
                .buildReimbursementListRequest(
                        LocalDateTime.of(2026, 7, 11, 8, 0),
                        LocalDateTime.of(2026, 7, 11, 9, 30),
                        2);

        assertThat(request).containsEntry("apply_state", 4)
                .containsEntry("complete_start_time", "2026-07-11 08:00:00")
                .containsEntry("complete_end_time", "2026-07-11 09:30:00")
                .containsEntry("page_index", 2)
                .containsEntry("page_size", 20);
    }

    static FenbeitongVoucherConfigSaveReqVO validConfig() {
        FenbeitongVoucherConfigSaveReqVO request =
                new FenbeitongVoucherConfigSaveReqVO();
        request.setAccountBookNumber("011");
        request.setVoucherGroupNumber("PZZ8");
        request.setVoucherGroupNo("");
        request.setTemplateErpFid("779869");
        request.setCurrencyNumbers(Map.of("CNY", "PRE001"));
        request.setCategoryAccountNumbers(Map.of(
                "TRAVEL", "6601.09",
                "OFFICE", "6601.15"));
        request.setDepartmentDetailField("FDETAILID__FFLEX5");
        request.setEmployeeDetailField("FDETAILID__FFLEX7");
        request.setCreditAccountNumber("1002.01");
        request.setCreditDetailNumbers(
                Map.of("FDETAILID__FF100009", "31050179420000002440"));
        request.setExchangeRateTypeNumber("HLTX01_SYS");
        request.setExchangeRate(new BigDecimal("1.000000"));
        request.setSplitDeductibleTax(true);
        request.setTaxAccountNumber("2221.01.01.05");
        return request;
    }

}
