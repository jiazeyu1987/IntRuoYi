package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MesProBatchRecordJimuReportGatewayImplTest {

    private final MesProBatchRecordJimuReportGatewayImpl gateway = new MesProBatchRecordJimuReportGatewayImpl();

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void buildDesignerPath_returnsDirectReportEditorPathWithTenantId() {
        TenantContextHolder.setTenantId(1L);

        String path = gateway.buildDesignerPath("report-123");

        assertEquals("/jmreport/index/report-123?tenantId=1", path);
    }

    @Test
    void buildDesignerPath_withoutTenant_returnsDirectReportEditorPath() {
        String path = gateway.buildDesignerPath("report-123");

        assertEquals("/jmreport/index/report-123", path);
    }
}
