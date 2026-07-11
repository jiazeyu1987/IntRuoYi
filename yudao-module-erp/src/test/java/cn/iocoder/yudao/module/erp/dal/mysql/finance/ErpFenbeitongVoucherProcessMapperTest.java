package cn.iocoder.yudao.module.erp.dal.mysql.finance;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherProcessDO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ErpFenbeitongVoucherProcessMapperTest extends BaseDbUnitTest {

    @Resource
    private ErpFenbeitongVoucherProcessMapper processMapper;

    @Test
    void selectByIdempotencyKey_returnsMatchingRecord() {
        ErpFenbeitongVoucherProcessDO record = buildRecord("idem-001", "hash-001");
        processMapper.insert(record);

        ErpFenbeitongVoucherProcessDO selected =
                processMapper.selectByIdempotencyKey("idem-001");

        assertNotNull(selected);
        assertEquals(record.getId(), selected.getId());
        assertEquals("REIMB-001", selected.getSourceId());
    }

    @Test
    void selectBySourceId_returnsMatchingRecord() {
        ErpFenbeitongVoucherProcessDO record = buildRecord("idem-source", "hash-source");
        processMapper.insert(record);

        ErpFenbeitongVoucherProcessDO selected =
                processMapper.selectBySourceId("REIMB-001");

        assertNotNull(selected);
        assertEquals(record.getId(), selected.getId());
        assertEquals("idem-source", selected.getIdempotencyKey());
    }

    @Test
    void insert_rejectsDuplicateIdempotencyKeyInSameTenant() {
        processMapper.insert(buildRecord("idem-001", "hash-001"));

        assertThrows(DuplicateKeyException.class,
                () -> processMapper.insert(buildRecord("idem-001", "hash-002")));
    }

    private static ErpFenbeitongVoucherProcessDO buildRecord(
            String idempotencyKey, String contentHash) {
        ErpFenbeitongVoucherProcessDO record = new ErpFenbeitongVoucherProcessDO();
        record.setSourceSystem("FENBEITONG");
        record.setSourceType("REIMBURSEMENT");
        record.setSourceId("REIMB-001");
        record.setSourceCode("BX001");
        record.setIdempotencyKey(idempotencyKey);
        record.setContentHash(contentHash);
        record.setProcessStatus(ErpFenbeitongVoucherProcessDO.STATUS_PROCESSING);
        record.setProcessStage("PREPARED");
        record.setVoucherPayload("{}");
        return record;
    }

}
