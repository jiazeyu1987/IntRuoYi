package cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.MesProWorkOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertPojoEquals;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MesProWorkOrderMapperTest extends BaseDbUnitTest {

    @Resource
    private MesProWorkOrderMapper workOrderMapper;

    private MesProWorkOrderDO createWorkOrder(Consumer<MesProWorkOrderDO> consumer) {
        return randomPojo(MesProWorkOrderDO.class, workOrder -> {
            workOrder.setQuantity(new BigDecimal("10.00"));
            workOrder.setQuantityProduced(BigDecimal.ZERO);
            workOrder.setQuantityChanged(BigDecimal.ZERO);
            workOrder.setQuantityScheduled(BigDecimal.ZERO);
            workOrder.setTemporaryFrozen(Boolean.FALSE);
            workOrder.setParentId(0L);
            workOrder.setRequestDate(LocalDateTime.of(2026, 5, 16, 0, 0));
            consumer.accept(workOrder);
        });
    }

    @Test
    void testSelectPage_orderByTemporaryFrozenThenIdDesc() {
        MesProWorkOrderDO normalOlder = createWorkOrder(workOrder -> {
            workOrder.setCode("WO-NORMAL-OLD");
            workOrder.setTemporaryFrozen(Boolean.FALSE);
        });
        workOrderMapper.insert(normalOlder);

        MesProWorkOrderDO frozenOlder = createWorkOrder(workOrder -> {
            workOrder.setCode("WO-FROZEN-OLD");
            workOrder.setTemporaryFrozen(Boolean.TRUE);
        });
        workOrderMapper.insert(frozenOlder);

        MesProWorkOrderDO normalNewer = createWorkOrder(workOrder -> {
            workOrder.setCode("WO-NORMAL-NEW");
            workOrder.setTemporaryFrozen(Boolean.FALSE);
        });
        workOrderMapper.insert(normalNewer);

        MesProWorkOrderDO frozenNewer = createWorkOrder(workOrder -> {
            workOrder.setCode("WO-FROZEN-NEW");
            workOrder.setTemporaryFrozen(Boolean.TRUE);
        });
        workOrderMapper.insert(frozenNewer);

        MesProWorkOrderPageReqVO reqVO = new MesProWorkOrderPageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        PageResult<MesProWorkOrderDO> result = workOrderMapper.selectPage(reqVO);

        assertEquals(4, result.getTotal());
        List<MesProWorkOrderDO> list = result.getList();
        assertFalse(list.get(0).getTemporaryFrozen());
        assertFalse(list.get(1).getTemporaryFrozen());
        assertTrue(list.get(2).getTemporaryFrozen());
        assertTrue(list.get(3).getTemporaryFrozen());
        assertPojoEquals(normalNewer, list.get(0));
        assertPojoEquals(normalOlder, list.get(1));
        assertPojoEquals(frozenNewer, list.get(2));
        assertPojoEquals(frozenOlder, list.get(3));
    }
}
