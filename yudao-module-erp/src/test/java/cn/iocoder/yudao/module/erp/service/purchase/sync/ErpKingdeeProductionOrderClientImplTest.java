package cn.iocoder.yudao.module.erp.service.purchase.sync;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ErpKingdeeProductionOrderClientImplTest {

    @Test
    void fetchProductionOrders_usesConfiguredEndpointAndParsesRows() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeProductionOrderClientImpl client = new ErpKingdeeProductionOrderClientImpl(restTemplate);
        ErpKingdeeProperties properties = buildProperties("https://k3.example.com");

        server.expect(requestTo("https://k3.example.com/K3Cloud/Kingdee.BOS.WebApi.ServicesStub.AuthService.ValidateUser.common.kdsvc"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(containsString("username=kingdee-user")))
                .andRespond(withSuccess("{\"LoginResultType\":1}", MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.SET_COOKIE, "kdservice-sessionid=abc; Path=/"));

        server.expect(requestTo("https://k3.example.com/K3Cloud/Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.ExecuteBillQuery.common.kdsvc"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header(HttpHeaders.COOKIE, containsString("kdservice-sessionid=abc")))
                .andExpect(content().string(containsString("PRD_MO")))
                .andExpect(content().string(containsString("%22Limit%22%3A500")))
                .andExpect(content().string(containsString("FBillNo+%3C%3E+%27%27")))
                .andExpect(content().string(containsString("FMaterialId.FNumber+%3C%3E+%27%27")))
                .andExpect(content().string(containsString("FDocumentStatus+%3C%3E+%27Z%27")))
                .andExpect(content().string(containsString("FDate+%3E%3D+%272025-06-10%27")))
                .andExpect(content().string(containsString("FDate+%3C%3D+%272026-06-10%27")))
                .andExpect(content().string(containsString("FStatus+%3C%3E+%275%27")))
                .andRespond(withSuccess("""
                        [[310119,"881MO091049","A","2026-03-25T00:00:00","A001.01.053.001","ABS","TR558A",1.0,"2026-03-25T00:00:00","2026-03-25T00:00:00"," ","1","kg","千克"]]
                        """, MediaType.APPLICATION_JSON));

        List<ErpKingdeeProductionOrder> orders = client.fetchUnfinishedProductionOrders(
                properties, LocalDate.of(2025, 6, 10), LocalDate.of(2026, 6, 10));

        assertEquals(1, orders.size());
        assertEquals("310119", orders.get(0).getFid());
        assertEquals("881MO091049", orders.get(0).getBillNo());
        assertEquals("A001.01.053.001", orders.get(0).getMaterialNumber());
        assertEquals("kg", orders.get(0).getUnitCode());
        assertEquals("千克", orders.get(0).getUnitName());
        server.verify();
    }

    @Test
    void fetchUnfinishedProductionOrders_usesBillDateWindowAndParsesBillDate() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpKingdeeProductionOrderClientImpl client = new ErpKingdeeProductionOrderClientImpl(restTemplate);
        ErpKingdeeProperties properties = buildProperties("https://k3.example.com");

        server.expect(requestTo("https://k3.example.com/K3Cloud/Kingdee.BOS.WebApi.ServicesStub.AuthService.ValidateUser.common.kdsvc"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(containsString("username=kingdee-user")))
                .andRespond(withSuccess("{\"LoginResultType\":1}", MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.SET_COOKIE, "kdservice-sessionid=abc; Path=/"));

        server.expect(requestTo("https://k3.example.com/K3Cloud/Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.ExecuteBillQuery.common.kdsvc"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(containsString("FDate+%3E%3D+%272025-06-10%27")))
                .andExpect(content().string(containsString("FDate+%3C%3D+%272026-06-10%27")))
                .andRespond(withSuccess("""
                        [[310121,"123123123","C","2026-03-19T00:00:00","A001.01.053.001","ABS","TR558A-MNP-1",12.0,"","","","2","Pcs","Pcs"]]
                        """, MediaType.APPLICATION_JSON));

        List<ErpKingdeeProductionOrder> orders = client.fetchUnfinishedProductionOrders(
                properties, LocalDate.of(2025, 6, 10), LocalDate.of(2026, 6, 10));

        assertEquals(1, orders.size());
        assertEquals("123123123", orders.get(0).getBillNo());
        assertEquals(LocalDateTime.of(2026, 3, 19, 0, 0), orders.get(0).getBillDate());
        assertEquals("2", orders.get(0).getStatus());
        server.verify();
    }

    private static ErpKingdeeProperties buildProperties(String baseUrl) {
        ErpKingdeeProperties properties = new ErpKingdeeProperties();
        properties.setBaseUrl(baseUrl);
        properties.setAcctId("acct");
        properties.setUsername("kingdee-user");
        properties.setPassword("kingdee-password");
        properties.setLcid(2052);
        properties.getProductionOrder().setQueryLimit(500);
        return properties;
    }

}
