package cn.iocoder.yudao.module.mes;

import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MesProRouteVersionMapperTest {

    @Test
    void routeVersionMapper_shouldExposeVersionLookupContract() throws NoSuchMethodException {
        Method selectActive = MesProRouteVersionMapper.class.getMethod("selectActiveByRouteId", Long.class);
        Method selectByRouteIdAndVersionNo = MesProRouteVersionMapper.class.getMethod("selectByRouteIdAndVersionNo",
                Long.class, String.class);
        Method selectByRouteIds = MesProRouteVersionMapper.class.getMethod("selectListByRouteIds", Collection.class);
        Method selectMaxVersionNo = MesProRouteVersionMapper.class.getMethod("selectMaxVersionNoByRouteId", Long.class);

        assertNotNull(selectActive);
        assertNotNull(selectByRouteIdAndVersionNo);
        assertNotNull(selectByRouteIds);
        assertEquals(String.class, selectMaxVersionNo.getReturnType());
    }

    @Test
    void routeScheduleConfigMapper_shouldExposeCopyAndProcessLookupContract() throws NoSuchMethodException {
        Method selectByVersion = MesProRouteScheduleConfigMapper.class.getMethod("selectListByRouteVersionId", Long.class);
        Method selectByProcess = MesProRouteScheduleConfigMapper.class.getMethod("selectByRouteVersionIdAndRouteProcessId",
                Long.class, Long.class);
        Method legacySelectByItem = MesProRouteScheduleConfigMapper.class.getMethod("selectByRouteVersionIdAndItemIdAndRouteProcessId",
                Long.class, Long.class, Long.class);
        Method updateCopied = MesProRouteScheduleConfigMapper.class.getMethod("updateCopiedConfigVersion",
                Long.class, String.class, BigDecimal.class);

        assertNotNull(selectByVersion);
        assertNotNull(selectByProcess);
        assertNotNull(legacySelectByItem);
        assertEquals(int.class, updateCopied.getReturnType());
    }
}
