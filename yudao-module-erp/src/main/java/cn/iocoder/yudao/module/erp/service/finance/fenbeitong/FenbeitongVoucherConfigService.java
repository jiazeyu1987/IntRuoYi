package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigSaveReqVO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public interface FenbeitongVoucherConfigService {

    FenbeitongVoucherConfigRespVO getConfig();

    void saveConfig(FenbeitongVoucherConfigSaveReqVO request);

    FenbeitongVoucherProcessCommand buildCommand(
            String fixedJson, LocalDate voucherDate, int year, int period);

    FenbeitongVoucherProcessCommand buildMockCommand();

    FenbeitongOpenApiProperties buildOpenApiProperties();

    Map<String, Object> buildReimbursementListRequest(
            LocalDateTime windowStart, LocalDateTime windowEnd, int pageIndex);

}
