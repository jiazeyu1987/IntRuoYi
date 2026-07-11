package cn.iocoder.yudao.module.erp.dal.mysql.finance;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherConfigDO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ErpFenbeitongVoucherConfigMapperTest extends BaseDbUnitTest {

    @Resource
    private ErpFenbeitongVoucherConfigMapper voucherConfigMapper;

    @Test
    void selectByConfigKey_returnsLongJsonConfiguration() {
        ErpFenbeitongVoucherConfigDO config =
                new ErpFenbeitongVoucherConfigDO();
        config.setConfigKey("yudao.erp.fenbeitong-voucher.config");
        config.setConfigJson("{\"payload\":\"" + "x".repeat(2000) + "\"}");
        voucherConfigMapper.insert(config);

        ErpFenbeitongVoucherConfigDO selected =
                voucherConfigMapper.selectByConfigKey(
                        "yudao.erp.fenbeitong-voucher.config");

        assertNotNull(selected);
        assertEquals(config.getId(), selected.getId());
        assertEquals(config.getConfigJson(), selected.getConfigJson());
    }

}
