package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.test.core.util.AssertUtils;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteServiceImplTest {

    @InjectMocks
    private MesProRouteServiceImpl routeService;

    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @Mock
    private MesProRouteProductService routeProductService;
    @Mock
    private MesProRouteProductBomService routeProductBomService;
    @Mock
    private MesMdItemService itemService;

    @Test
    void updateRouteStatus_shouldEnableRouteEvenWithoutRouteProductBomConsumption() {
        Long routeId = 1001L;
        Long productId = 2001L;

        MesProRouteDO route = MesProRouteDO.builder()
                .id(routeId)
                .status(CommonStatusEnum.DISABLE.getStatus())
                .build();
        MesProRouteProcessDO process = MesProRouteProcessDO.builder()
                .id(3001L)
                .routeId(routeId)
                .keyFlag(true)
                .build();
        MesProRouteProductDO product = MesProRouteProductDO.builder()
                .id(4001L)
                .routeId(routeId)
                .itemId(productId)
                .build();
        MesMdItemDO item = MesMdItemDO.builder()
                .id(productId)
                .name("冠状动脉棘突球囊扩张导管")
                .build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessService.getRouteProcessListByRouteId(routeId)).thenReturn(List.of(process));
        lenient().when(routeProductService.getRouteProductListByRouteId(routeId)).thenReturn(List.of(product));
        lenient().when(routeProductBomService.getRouteProductBomList(routeId, null, productId)).thenReturn(emptyList());
        lenient().when(itemService.validateItemExists(productId)).thenReturn(item);

        assertDoesNotThrow(() -> routeService.updateRouteStatus(routeId, CommonStatusEnum.ENABLE.getStatus()));

        verify(routeProductService, never()).getRouteProductListByRouteId(eq(routeId));
        verify(routeProductBomService, never()).getRouteProductBomList(any(), any(), any());
        verify(itemService, never()).validateItemExists(any());
        verify(routeMapper).updateById(any(MesProRouteDO.class));
    }

    @Test
    void updateRouteStatus_shouldKeepKeyProcessRequirement() {
        Long routeId = 1002L;

        MesProRouteDO route = MesProRouteDO.builder()
                .id(routeId)
                .status(CommonStatusEnum.DISABLE.getStatus())
                .build();
        MesProRouteProcessDO process = MesProRouteProcessDO.builder()
                .id(3002L)
                .routeId(routeId)
                .keyFlag(false)
                .build();

        when(routeMapper.selectById(routeId)).thenReturn(route);
        when(routeProcessService.getRouteProcessListByRouteId(routeId)).thenReturn(List.of(process));

        AssertUtils.assertServiceException(
                () -> routeService.updateRouteStatus(routeId, CommonStatusEnum.ENABLE.getStatus()),
                ErrorCodeConstants.PRO_ROUTE_ENABLE_NO_KEY_PROCESS
        );

        verify(routeMapper, never()).updateById(any(MesProRouteDO.class));
        verify(routeProductService, never()).getRouteProductListByRouteId(eq(routeId));
        verify(routeProductBomService, never()).getRouteProductBomList(any(), any(), any());
    }
}
