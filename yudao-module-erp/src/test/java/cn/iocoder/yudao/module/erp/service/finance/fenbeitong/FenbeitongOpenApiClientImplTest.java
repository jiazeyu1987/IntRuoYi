package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FenbeitongOpenApiClientImplTest {

    @Test
    void queryReimbursementDetail_rejectsMissingAccessTokenBeforeHttp() {
        RestTemplate restTemplate = new RestTemplate();
        FenbeitongOpenApiClient client = new FenbeitongOpenApiClientImpl(restTemplate);
        FenbeitongOpenApiProperties properties = validProperties();
        properties.setAccessToken("");

        ServiceException exception = assertThrows(ServiceException.class,
                () -> client.queryReimbursementDetail(properties,
                        Map.of("reimb_id", "REIMB-001")));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.FENBEITONG_SOURCE_TOKEN_MISSING.getCode());
    }

    @Test
    void queryReimbursementList_postsAccessTokenHeaderAndReturnsJson() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(restTemplate).build();
        FenbeitongOpenApiClient client = new FenbeitongOpenApiClientImpl(restTemplate);
        server.expect(once(), requestTo("https://openapi.example.com/openapi/reimbursement/v1/list"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("access-token", "token-001"))
                .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(content().json("{\"page_index\":1,\"page_size\":50}"))
                .andRespond(withSuccess("""
                        {"code":"0","msg":"success","data":{"total":1,
                        "list":[{"reimb_id":"REIMB-001"}]}}
                        """, MediaType.APPLICATION_JSON));

        JsonNode result = client.queryReimbursementList(validProperties(),
                Map.of("page_index", 1, "page_size", 50));

        assertThat(result.path("data").path("list").get(0)
                .path("reimb_id").asText()).isEqualTo("REIMB-001");
        server.verify();
    }

    @Test
    void queryReimbursementDetail_surfacesTokenRejection() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(restTemplate).build();
        FenbeitongOpenApiClient client = new FenbeitongOpenApiClientImpl(restTemplate);
        server.expect(once(), requestTo("https://openapi.example.com/openapi/reimbursement/v2/detail"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("access-token", "token-001"))
                .andRespond(withSuccess("""
                        {"code":"401","msg":"access token invalid"}
                        """, MediaType.APPLICATION_JSON));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> client.queryReimbursementDetail(validProperties(),
                        Map.of("reimb_id", "REIMB-001")));

        assertThat(exception.getCode())
                .isEqualTo(ErrorCodeConstants.FENBEITONG_SOURCE_AUTH_FAILED.getCode());
        assertThat(exception.getMessage()).contains("access token invalid");
        server.verify();
    }

    @Test
    void clientExposesOnlyDocumentedReadEndpoints() {
        Set<String> methodNames = Arrays.stream(
                        FenbeitongOpenApiClient.class.getDeclaredMethods())
                .map(java.lang.reflect.Method::getName)
                .collect(Collectors.toSet());

        assertThat(methodNames).containsExactlyInAnyOrder(
                "queryBusinessBillList",
                "queryBusinessBillDetail",
                "queryReimbursementList",
                "queryReimbursementDetail");
        assertThat(methodNames).noneMatch(name -> name.matches("(?i).*(save|submit|audit|delete).*"));
    }

    private static FenbeitongOpenApiProperties validProperties() {
        FenbeitongOpenApiProperties properties = new FenbeitongOpenApiProperties();
        properties.setBaseUrl("https://openapi.example.com/");
        properties.setAccessToken("token-001");
        return properties;
    }

}
