package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder;

import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderRespVO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MesProScheduleOrderRespVOContractTest {

    @Test
    void scheduleOrderResponse_shouldExposePlanningTimeFields() throws NoSuchFieldException {
        assertEquals(LocalDateTime.class, MesProScheduleOrderRespVO.class.getDeclaredField("latestStartTime").getType());
        assertEquals(LocalDateTime.class, MesProScheduleOrderRespVO.class.getDeclaredField("plannedStartTime").getType());
        assertEquals(LocalDateTime.class, MesProScheduleOrderRespVO.class.getDeclaredField("plannedEndTime").getType());
    }

    @Test
    void scheduleOrderResponse_shouldExposeSourceSnapshotForTraceability() throws NoSuchFieldException {
        assertEquals(String.class, MesProScheduleOrderRespVO.class.getDeclaredField("sourceSnapshotJson").getType());
    }

}
