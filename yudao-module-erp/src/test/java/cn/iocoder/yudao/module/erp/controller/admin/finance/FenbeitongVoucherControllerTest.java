package cn.iocoder.yudao.module.erp.controller.admin.finance;

import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherProcessReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfiguredProcessReqVO;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherProcessCommand;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FenbeitongVoucherControllerTest {

    @Test
    void endpointsUseExpectedPathsAndRequireConfiguredPermissions() throws Exception {
        RequestMapping requestMapping =
                FenbeitongVoucherController.class.getAnnotation(RequestMapping.class);
        assertThat(requestMapping.value()).containsExactly("/erp/fenbeitong-voucher");

        assertEndpoint("previewFixedJson", "/preview-fixed-json",
                FenbeitongVoucherProcessReqVO.class,
                "@ss.hasPermission('erp:fenbeitong-voucher:query')");
        assertEndpoint("saveFixedJson", "/save-fixed-json",
                FenbeitongVoucherProcessReqVO.class,
                "@ss.hasPermission('erp:fenbeitong-voucher:save')");
        var getMethod = FenbeitongVoucherController.class.getMethod(
                "getProcessBySourceId", String.class);
        assertEquals("@ss.hasPermission('erp:fenbeitong-voucher:query')",
                getMethod.getAnnotation(PreAuthorize.class).value());
        assertThat(getMethod.getAnnotation(GetMapping.class).value())
                .containsExactly("/process/get");
        var viewMethod = FenbeitongVoucherController.class.getMethod(
                "viewErpVoucher", String.class);
        assertEquals("@ss.hasPermission('erp:fenbeitong-voucher:query')",
                viewMethod.getAnnotation(PreAuthorize.class).value());
        assertThat(viewMethod.getAnnotation(GetMapping.class).value())
                .containsExactly("/erp-view");
        assertPermissionGet("queryErpVoucherBusinessInfo", "/erp-business-info",
                "@ss.hasPermission('erp:fenbeitong-voucher:config')");
        assertPermissionGet("getConfig", "/config/get",
                "@ss.hasPermission('erp:fenbeitong-voucher:query')");
        assertPermissionPut("saveConfig", "/config/save",
                FenbeitongVoucherConfigSaveReqVO.class,
                "@ss.hasPermission('erp:fenbeitong-voucher:config')");
        assertEndpoint("previewConfiguredFixedJson", "/preview-configured-fixed-json",
                FenbeitongVoucherConfiguredProcessReqVO.class,
                "@ss.hasPermission('erp:fenbeitong-voucher:query')");
        assertEndpoint("saveConfiguredFixedJson", "/save-configured-fixed-json",
                FenbeitongVoucherConfiguredProcessReqVO.class,
                "@ss.hasPermission('erp:fenbeitong-voucher:save')");
    }

    @Test
    void processRequestMapsAllFieldsToCommand() {
        FenbeitongVoucherProcessReqVO request = new FenbeitongVoucherProcessReqVO();
        request.setFixedJson("{\"code\":\"0\"}");
        request.setVoucherDate(LocalDate.of(2026, 1, 23));
        request.setYear(2026);
        request.setPeriod(1);
        request.setAccountBookNumber("011");
        request.setVoucherGroupNumber("PZZ8");
        request.setVoucherGroupNo("");
        request.setTemplateErpFid("779869");
        request.setCurrencyNumbers(Map.of("CNY", "PRE001"));
        request.setCategoryAccountNumbers(Map.of("TRAVEL", "6601.09"));
        request.setDepartmentDetailField("FDETAILID__FFLEX5");
        request.setEmployeeDetailField("FDETAILID__FFLEX7");
        request.setCreditAccountNumber("1002.01");
        request.setCreditDetailNumbers(
                Map.of("FDETAILID__FF100009", "31050179420000002440"));
        request.setExchangeRateTypeNumber("HLTX01_SYS");
        request.setExchangeRate(new BigDecimal("1.000000"));
        request.setSplitDeductibleTax(true);
        request.setTaxAccountNumber("2221.01.01.05");

        FenbeitongVoucherProcessCommand command = request.toCommand();

        assertThat(command.fixedJson()).isEqualTo(request.getFixedJson());
        assertThat(command.voucherDate()).isEqualTo(request.getVoucherDate());
        assertThat(command.year()).isEqualTo(2026);
        assertThat(command.period()).isEqualTo(1);
        assertThat(command.accountBookNumber()).isEqualTo("011");
        assertThat(command.voucherGroupNumber()).isEqualTo("PZZ8");
        assertThat(command.templateErpFid()).isEqualTo("779869");
        assertThat(command.currencyNumbers()).containsEntry("CNY", "PRE001");
        assertThat(command.categoryAccountNumbers()).containsEntry("TRAVEL", "6601.09");
        assertThat(command.departmentDetailField()).isEqualTo("FDETAILID__FFLEX5");
        assertThat(command.employeeDetailField()).isEqualTo("FDETAILID__FFLEX7");
        assertThat(command.creditAccountNumber()).isEqualTo("1002.01");
        assertThat(command.creditDetailNumbers())
                .containsEntry("FDETAILID__FF100009", "31050179420000002440");
        assertThat(command.exchangeRateTypeNumber()).isEqualTo("HLTX01_SYS");
        assertThat(command.exchangeRate()).isEqualByComparingTo("1.000000");
        assertThat(command.splitDeductibleTax()).isTrue();
        assertThat(command.taxAccountNumber()).isEqualTo("2221.01.01.05");
    }

    private static void assertEndpoint(String methodName, String path,
                                       Class<?> requestType,
                                       String permission) throws Exception {
        var method = FenbeitongVoucherController.class.getMethod(
                methodName, requestType);
        assertEquals(permission, method.getAnnotation(PreAuthorize.class).value());
        assertThat(method.getAnnotation(PostMapping.class).value()).containsExactly(path);
    }

    private static void assertPermissionGet(String methodName, String path,
                                            String permission)
            throws Exception {
        var method = FenbeitongVoucherController.class.getMethod(methodName);
        assertEquals(permission, method.getAnnotation(PreAuthorize.class).value());
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly(path);
    }

    private static void assertPermissionPut(String methodName, String path,
                                            Class<?> requestType,
                                            String permission) throws Exception {
        var method = FenbeitongVoucherController.class.getMethod(methodName, requestType);
        assertEquals(permission, method.getAnnotation(PreAuthorize.class).value());
        assertThat(method.getAnnotation(PutMapping.class).value()).containsExactly(path);
    }

}
