package cn.iocoder.yudao.module.mes;

import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderDailyCompareMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MesProScheduleOrderMapperTest {

    @Test
    void scheduleOrderMapper_shouldExposeRouteAndProgressQueryContract() throws NoSuchMethodException {
        Method selectWithoutRoute = MesProScheduleOrderMapper.class.getMethod("selectListWithoutRoute");
        Method selectAutoSchedulable = MesProScheduleOrderMapper.class.getMethod("selectAutoSchedulableByIds", Collection.class);
        Method updateProgress = MesProScheduleOrderMapper.class.getMethod("updateProgress",
                Long.class, BigDecimal.class, BigDecimal.class, BigDecimal.class);

        assertNotNull(selectWithoutRoute);
        assertNotNull(selectAutoSchedulable);
        assertEquals(int.class, updateProgress.getReturnType());
    }

    @Test
    void scheduleOrderProcessMapper_shouldExposeRouteVersionAndProgressContract() throws NoSuchMethodException {
        Method selectByRouteVersion = MesProScheduleOrderProcessMapper.class.getMethod("selectListByRouteVersionId", Long.class);
        Method updateProgress = MesProScheduleOrderProcessMapper.class.getMethod("updateProgress",
                Long.class, BigDecimal.class, BigDecimal.class, BigDecimal.class);

        assertNotNull(selectByRouteVersion);
        assertEquals(int.class, updateProgress.getReturnType());
    }

    @Test
    void dailyCompareMapper_shouldExposeDailyVarianceContract() throws NoSuchMethodException {
        Method selectByOrderDate = MesProScheduleOrderDailyCompareMapper.class.getMethod("selectListByScheduleOrderIdAndDateRange",
                Long.class, LocalDate.class, LocalDate.class);
        Method selectByProcessDates = MesProScheduleOrderDailyCompareMapper.class.getMethod("selectListByProcessIdsAndDateRange",
                Collection.class, LocalDate.class, LocalDate.class);

        assertNotNull(selectByOrderDate);
        assertNotNull(selectByProcessDates);
    }
}
