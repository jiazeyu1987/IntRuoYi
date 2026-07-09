package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.product.MesProRouteProductBindFromWorkOrdersRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.product.MesProRouteProductCopyReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.product.MesProRouteProductSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductBomDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductBomMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;

/**
 * MES 工艺路线产品 Service 实现类
 *
 * @author 瑛泰源码
 */
@Service
@Validated
public class MesProRouteProductServiceImpl implements MesProRouteProductService {

    @Resource
    private MesProRouteProductMapper routeProductMapper;
    @Resource
    private MesProRouteProductBomMapper routeProductBomMapper;
    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesMdItemMapper itemMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;

    @Resource
    @Lazy
    private MesProRouteService routeService;
    @Resource
    @Lazy
    private MesProRouteProductBomService routeProductBomService;

    @Override
    public Long createRouteProduct(MesProRouteProductSaveReqVO createReqVO) {
        // 1.0 已启用的工艺路线，不允许操作
        routeService.validateRouteNotEnable(createReqVO.getRouteId());
        // 1.1 校验产品唯一性（一个产品只能关联一条工艺路线）
        validateItemUnique(null, createReqVO.getItemId());

        // 2. 插入
        MesProRouteProductDO routeProduct = BeanUtils.toBean(createReqVO, MesProRouteProductDO.class);
        routeProductMapper.insert(routeProduct);
        return routeProduct.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long copyRouteProduct(MesProRouteProductCopyReqVO copyReqVO) {
        MesProRouteProductDO sourceProduct = routeProductMapper.selectById(copyReqVO.getSourceRouteProductId());
        validateRouteProductExists(sourceProduct);
        routeService.validateRouteNotEnable(sourceProduct.getRouteId());
        validateItemUnique(null, copyReqVO.getTargetItemId());

        MesProRouteProductDO targetProduct = BeanUtils.toBean(sourceProduct, MesProRouteProductDO.class);
        targetProduct.setId(null);
        targetProduct.setRouteId(sourceProduct.getRouteId());
        targetProduct.setItemId(copyReqVO.getTargetItemId());
        targetProduct.setQuantity(copyReqVO.getQuantity() != null ? copyReqVO.getQuantity() : sourceProduct.getQuantity());
        targetProduct.setProductionTime(copyReqVO.getProductionTime() != null
                ? copyReqVO.getProductionTime() : sourceProduct.getProductionTime());
        targetProduct.setTimeUnitType(copyReqVO.getTimeUnitType() != null
                ? copyReqVO.getTimeUnitType() : sourceProduct.getTimeUnitType());
        targetProduct.setRemark(copyReqVO.getRemark() != null ? copyReqVO.getRemark() : sourceProduct.getRemark());
        routeProductMapper.insert(targetProduct);

        for (MesProRouteProductBomDO sourceBom : routeProductBomMapper.selectListByRouteIdAndProductId(
                sourceProduct.getRouteId(), sourceProduct.getItemId())) {
            MesProRouteProductBomDO targetBom = BeanUtils.toBean(sourceBom, MesProRouteProductBomDO.class);
            targetBom.setId(null);
            targetBom.setRouteId(sourceProduct.getRouteId());
            targetBom.setProductId(copyReqVO.getTargetItemId());
            routeProductBomMapper.insert(targetBom);
        }
        return targetProduct.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteProductBindFromWorkOrdersRespVO bindFromWorkOrders(Long routeId) {
        routeService.validateRouteNotEnable(routeId);
        MesProRouteDO route = routeMapper.selectById(routeId);
        if (route == null) {
            throw exception(PRO_ROUTE_NOT_EXISTS);
        }
        String routeName = StrUtil.trim(route.getName());
        if (StrUtil.isBlank(routeName)) {
            throw exception(PRO_ROUTE_PRODUCT_ROUTE_NAME_EMPTY);
        }

        List<MesMdItemDO> sameNameItems = itemMapper.selectListByName(routeName);
        if (CollUtil.isEmpty(sameNameItems)) {
            throw exception(PRO_ROUTE_PRODUCT_WORK_ORDER_MATCH_EMPTY, routeName);
        }
        List<Long> sameNameItemIds = sameNameItems.stream()
                .map(MesMdItemDO::getId)
                .distinct()
                .toList();
        Set<Long> workOrderProductIds = workOrderMapper.selectListByProductIds(sameNameItemIds).stream()
                .map(MesProWorkOrderDO::getProductId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesMdItemDO> matchedItemMap = sameNameItems.stream()
                .filter(item -> workOrderProductIds.contains(item.getId()))
                .collect(Collectors.toMap(MesMdItemDO::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        if (matchedItemMap.isEmpty()) {
            throw exception(PRO_ROUTE_PRODUCT_WORK_ORDER_MATCH_EMPTY, routeName);
        }

        List<MesProRouteProductDO> existingBindings =
                routeProductMapper.selectListByItemIds(matchedItemMap.keySet());
        Set<Long> existingCurrentRouteItemIds = existingBindings.stream()
                .filter(binding -> ObjUtil.equal(binding.getRouteId(), routeId))
                .map(MesProRouteProductDO::getItemId)
                .collect(Collectors.toSet());
        List<String> conflictItemCodes = existingBindings.stream()
                .filter(binding -> ObjUtil.notEqual(binding.getRouteId(), routeId))
                .map(MesProRouteProductDO::getItemId)
                .distinct()
                .map(matchedItemMap::get)
                .filter(ObjUtil::isNotNull)
                .map(MesMdItemDO::getCode)
                .toList();
        if (CollUtil.isNotEmpty(conflictItemCodes)) {
            throw exception(PRO_ROUTE_PRODUCT_ITEM_BOUND_OTHER_ROUTE, String.join("、", conflictItemCodes));
        }

        int createdCount = 0;
        for (MesMdItemDO item : matchedItemMap.values()) {
            if (existingCurrentRouteItemIds.contains(item.getId())) {
                continue;
            }
            MesProRouteProductDO routeProduct = MesProRouteProductDO.builder()
                    .routeId(routeId)
                    .itemId(item.getId())
                    .quantity(1)
                    .productionTime(BigDecimal.ONE)
                    .timeUnitType("MINUTE")
                    .remark("生产订单自动补齐")
                    .build();
            routeProductMapper.insert(routeProduct);
            createdCount++;
        }

        return MesProRouteProductBindFromWorkOrdersRespVO.builder()
                .routeId(routeId)
                .routeName(routeName)
                .matchedCount(matchedItemMap.size())
                .existingCount(existingCurrentRouteItemIds.size())
                .createdCount(createdCount)
                .itemCodes(matchedItemMap.values().stream().map(MesMdItemDO::getCode).toList())
                .build();
    }

    @Override
    public void updateRouteProduct(MesProRouteProductSaveReqVO updateReqVO) {
        // 1.0 已启用的工艺路线，不允许操作
        routeService.validateRouteNotEnable(updateReqVO.getRouteId());
        // 1.1 校验存在
        validateRouteProductExists(updateReqVO.getId());
        // 1.2 校验产品唯一性
        validateItemUnique(updateReqVO.getId(), updateReqVO.getItemId());

        // 2. 更新
        MesProRouteProductDO updateObj = BeanUtils.toBean(updateReqVO, MesProRouteProductDO.class);
        routeProductMapper.updateById(updateObj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRouteProduct(Long id) {
        // 1.1 校验存在
        MesProRouteProductDO routeProduct = routeProductMapper.selectById(id);
        validateRouteProductExists(routeProduct);
        // 1.2 已启用的工艺路线，不允许操作
        routeService.validateRouteNotEnable(routeProduct.getRouteId());

        // 2.1 级联删除关联的 BOM
        routeProductBomService.deleteRouteProductBomByRouteIdAndProductId(routeProduct.getRouteId(), routeProduct.getItemId());
        // 2.2 删除产品关联
        routeProductMapper.deleteById(id);
    }

    private void validateRouteProductExists(Long id) {
        if (routeProductMapper.selectById(id) == null) {
            throw exception(PRO_ROUTE_PRODUCT_NOT_EXISTS);
        }
    }

    private void validateRouteProductExists(MesProRouteProductDO routeProduct) {
        if (routeProduct == null) {
            throw exception(PRO_ROUTE_PRODUCT_NOT_EXISTS);
        }
    }

    private void validateItemUnique(Long id, Long itemId) {
        MesProRouteProductDO existing = routeProductMapper.selectByItemId(itemId);
        if (existing == null) {
            return;
        }
        if (ObjUtil.notEqual(existing.getId(), id)) {
            throw exception(PRO_ROUTE_PRODUCT_ITEM_DUPLICATE);
        }
    }

    @Override
    public MesProRouteProductDO getRouteProduct(Long id) {
        return routeProductMapper.selectById(id);
    }

    @Override
    public MesProRouteProductDO getRouteProductByItemId(Long itemId) {
        return routeProductMapper.selectByItemId(itemId);
    }

    @Override
    public List<MesProRouteProductDO> getRouteProductListByRouteId(Long routeId) {
        return routeProductMapper.selectListByRouteId(routeId);
    }

    @Override
    public void deleteRouteProductByRouteId(Long routeId) {
        routeProductMapper.deleteByRouteId(routeId);
    }

}
