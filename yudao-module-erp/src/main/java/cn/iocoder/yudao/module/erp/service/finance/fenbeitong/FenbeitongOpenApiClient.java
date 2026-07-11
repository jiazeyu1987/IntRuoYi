package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

public interface FenbeitongOpenApiClient {

    JsonNode queryBusinessBillList(FenbeitongOpenApiProperties properties,
                                   Map<String, Object> requestPayload);

    JsonNode queryBusinessBillDetail(FenbeitongOpenApiProperties properties,
                                     Map<String, Object> requestPayload);

    JsonNode queryReimbursementList(FenbeitongOpenApiProperties properties,
                                    Map<String, Object> requestPayload);

    JsonNode queryReimbursementDetail(FenbeitongOpenApiProperties properties,
                                      Map<String, Object> requestPayload);

}
