package cn.iocoder.yudao.module.dcc.service.position;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import jakarta.annotation.Resource;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Import(DccApprovalPositionConfigPackageServiceImpl.class)
class DccApprovalPositionConfigPackageServiceImplTest extends BaseDbUnitTest {

    @Resource
    private DccApprovalPositionConfigPackageServiceImpl configPackageService;

    @Test
    void importPackage_shouldAllowEmptyPositionsRoundTrip() {
        DccApprovalPositionConfigPackageServiceImpl.DccApprovalPositionConfigPackage payload =
                new DccApprovalPositionConfigPackageServiceImpl.DccApprovalPositionConfigPackage();
        payload.setPackageVersion("1");

        configPackageService.importPackage(JsonUtils.toJsonByte(payload));

        String exported = new String(configPackageService.exportPackage());
        assertEquals("{\"packageVersion\":\"1\",\"positions\":[]}", exported);
    }
}
