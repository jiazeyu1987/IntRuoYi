package cn.iocoder.yudao.module.erp.service.finance.kingdee;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;
import org.springframework.test.web.client.MockRestServiceServer;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ErpKingdeeVoucherClientImplTest {

    @Test
    void saveVoucher_postsGlVoucherSaveRequestAndReturnsIdentifiers() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeVoucherClient client = new ErpKingdeeVoucherClientImpl(restTemplate);

        expectLogin(server);
        server.expect(once(), requestTo(serviceUrl("DynamicFormService.Save")))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("formid=GL_VOUCHER")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FENBEITONG-MOCK-001")))
                .andRespond(withSuccess("""
                        {"Result":{"ResponseStatus":{"IsSuccess":true,
                        "SuccessEntitys":[{"Id":88001,"Number":"8"}]}}}
                        """, MediaType.APPLICATION_JSON));

        ErpKingdeeVoucherSaveResult result =
                client.saveVoucher(buildProperties(), buildSavePayload());

        assertThat(result.getErpFid()).isEqualTo("88001");
        assertThat(result.getErpNumber()).isEqualTo("8");
        assertThat(result.isSaved()).isTrue();
        server.verify();
    }

    @Test
    void viewVoucher_postsReadOnlyGlVoucherViewAndReturnsModel() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeVoucherClient client = new ErpKingdeeVoucherClientImpl(restTemplate);

        expectLogin(server);
        server.expect(once(), requestTo(serviceUrl("DynamicFormService.View")))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("formid=GL_VOUCHER")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("88001")))
                .andRespond(withSuccess("""
                        {"Result":{"ResponseStatus":{"IsSuccess":true},
                        "Result":{"FID":88001,"FBillNo":"8","FDocumentStatus":"Z"}}}
                        """, MediaType.APPLICATION_JSON));

        ErpKingdeeVoucherViewResult result = client.viewVoucher(buildProperties(), "88001");

        assertThat(result.getErpFid()).isEqualTo("88001");
        assertThat(result.getModel().path("FBillNo").asText()).isEqualTo("8");
        assertThat(result.getModel().path("FDocumentStatus").asText()).isEqualTo("Z");
        server.verify();
    }

    @Test
    void queryVouchers_forcesReadOnlyGlVoucherQueryAndReturnsRows() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeVoucherClient client = new ErpKingdeeVoucherClientImpl(restTemplate);

        expectLogin(server);
        server.expect(once(), requestTo(serviceUrl("DynamicFormService.ExecuteBillQuery")))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("GL_VOUCHER")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FVOUCHERID")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FVOUCHERGROUPNO")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FENBEITONG-MOCK-001")))
                .andRespond(withSuccess("[[88001,\"8\"]]", MediaType.APPLICATION_JSON));

        JsonNode rows = client.queryVouchers(buildProperties(), Map.of(
                "FieldKeys", "FVOUCHERID,FVOUCHERGROUPNO",
                "FilterString", "FEXPLANATION='FENBEITONG-MOCK-001'",
                "StartRow", 0,
                "Limit", 10));

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get(0).asText()).isEqualTo("88001");
        assertThat(rows.get(0).get(1).asText()).isEqualTo("8");
        server.verify();
    }

    @Test
    void queryVoucherBusinessInfo_postsReadOnlyGlVoucherMetadataRequest() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeVoucherClient client = new ErpKingdeeVoucherClientImpl(restTemplate);

        expectLogin(server);
        server.expect(once(), requestTo(serviceUrl("DynamicFormService.QueryBusinessInfo")))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("formid=GL_VOUCHER")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("GL_VOUCHER")))
                .andRespond(withSuccess("""
                        {"Result":{"ResponseStatus":{"IsSuccess":true},
                        "BusinessInfo":{"FormId":"GL_VOUCHER","FieldKeys":["FAccountBookID","FEntity"]}}}
                        """, MediaType.APPLICATION_JSON));

        JsonNode businessInfo = client.queryVoucherBusinessInfo(buildProperties());

        assertThat(businessInfo.path("Result").path("ResponseStatus")
                .path("IsSuccess").asBoolean()).isTrue();
        assertThat(businessInfo.path("Result").path("BusinessInfo")
                .path("FormId").asText()).isEqualTo("GL_VOUCHER");
        server.verify();
    }

    @Test
    void saveVoucher_surfacesExplicitKingdeeRejection() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeVoucherClient client = new ErpKingdeeVoucherClientImpl(restTemplate);

        expectLogin(server);
        server.expect(once(), requestTo(serviceUrl("DynamicFormService.Save")))
                .andRespond(withSuccess("""
                        {"Result":{"ResponseStatus":{"IsSuccess":false,
                        "Errors":[{"Message":"voucher period is closed"}]}}}
                        """, MediaType.APPLICATION_JSON));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> client.saveVoucher(buildProperties(), buildSavePayload()));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_REQUEST_REJECTED.getCode());
        assertThat(exception.getMessage()).contains("voucher period is closed");
        server.verify();
    }

    @Test
    void saveVoucher_rejectsNominalSuccessWithoutRealIdentifiers() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeVoucherClient client = new ErpKingdeeVoucherClientImpl(restTemplate);

        expectLogin(server);
        server.expect(once(), requestTo(serviceUrl("DynamicFormService.Save")))
                .andRespond(withSuccess("""
                        {"Result":{"ResponseStatus":{"IsSuccess":true,"SuccessEntitys":[]}}}
                        """, MediaType.APPLICATION_JSON));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> client.saveVoucher(buildProperties(), buildSavePayload()));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_RESPONSE_INVALID.getCode());
        assertThat(exception.getMessage()).contains("SuccessEntitys");
        server.verify();
    }

    @Test
    void saveVoucher_classifiesTransportInterruptionAsResultUnknownWithoutRetry() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeVoucherClient client = new ErpKingdeeVoucherClientImpl(restTemplate);

        expectLogin(server);
        server.expect(once(), requestTo(serviceUrl("DynamicFormService.Save")))
                .andRespond(request -> {
                    throw new IOException("connection reset after request dispatch");
                });

        ServiceException exception = assertThrows(ServiceException.class,
                () -> client.saveVoucher(buildProperties(), buildSavePayload()));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.KINGDEE_VOUCHER_RESULT_UNKNOWN.getCode());
        assertThat(exception.getMessage()).contains("result is unknown");
        server.verify();
    }

    @Test
    void voucherClient_exposesOnlyReadAndSaveOperations() throws IOException {
        Set<String> methodNames = Arrays.stream(ErpKingdeeVoucherClient.class.getDeclaredMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());
        assertThat(methodNames).containsExactlyInAnyOrder(
                "saveVoucher", "viewVoucher", "queryVouchers", "queryVoucherBusinessInfo");
        assertThat(methodNames).noneMatch(name -> name.matches("(?i).*(submit|audit|post|delete).*"));

        Path packagePath = Path.of(System.getProperty("basedir"),
                "src/main/java/cn/iocoder/yudao/module/erp/service/finance/kingdee");
        String productionSources;
        try (var files = Files.walk(packagePath)) {
            productionSources = files.filter(path -> path.toString().endsWith(".java"))
                    .map(path -> {
                        try {
                            return Files.readString(path);
                        } catch (IOException ex) {
                            throw new IllegalStateException(ex);
                        }
                    })
                    .collect(Collectors.joining("\n"));
        }
        assertThat(productionSources)
                .doesNotContain("DynamicFormService.Submit")
                .doesNotContain("DynamicFormService.Audit")
                .doesNotContain("DynamicFormService.Delete")
                .doesNotContain("submitVoucher")
                .doesNotContain("auditVoucher")
                .doesNotContain("postVoucher")
                .doesNotContain("deleteVoucher");
    }

    private static Map<String, Object> buildSavePayload() {
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("FEXPLANATION", "FENBEITONG-MOCK-001");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("NeedReturnFields", List.of("FID", "FBillNo"));
        payload.put("Model", model);
        return payload;
    }

    private static ErpKingdeeProperties buildProperties() {
        ErpKingdeeProperties properties = new ErpKingdeeProperties();
        properties.setBaseUrl("https://k3.example.com");
        properties.setAcctId("acct");
        properties.setUsername("kingdee-user");
        properties.setPassword("kingdee-password");
        properties.setLcid(2052);
        return properties;
    }

    private static void expectLogin(MockRestServiceServer server) {
        server.expect(once(), requestTo(serviceUrl("AuthService.ValidateUser")))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("username=kingdee-user")))
                .andRespond(withSuccess("{\"LoginResultType\":1}", MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.SET_COOKIE, "kdservice-sessionid=abc; Path=/"));
    }

    private static String serviceUrl(String service) {
        return "https://k3.example.com/K3Cloud/Kingdee.BOS.WebApi.ServicesStub."
                + service + ".common.kdsvc";
    }

}
