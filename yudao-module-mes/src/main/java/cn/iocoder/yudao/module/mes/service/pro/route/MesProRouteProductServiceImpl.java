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
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductBomMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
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
import java.util.Objects;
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
    private MesProRouteVersionMapper routeVersionMapper;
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
    @Resource
    private MesProRouteCandidateConfigService routeCandidateConfigService;

    @Override
    public Long createRouteProduct(MesProRouteProductSaveReqVO createReqVO) {
        MesProRouteVersionDO candidateVersion = resolveDraftCandidateVersion(
                createReqVO.getRouteVersionId(), createReqVO.getRouteId());
        if (candidateVersion != null) {
            routeCandidateConfigService.saveConfigSnapshot(candidateVersion.getId(), "products",
                    buildProductSnapshot(createReqVO));
            return candidateVersion.getId();
        }
        // 1.0 已启用的工艺路线，不允许操作
        routeService.validateRouteNotEnable(createReqVO.getRouteId());
        // 1.1 校验产品唯一性（一个产品只能关联一条工艺路线）
        validateItemUnique(null, createReqVO.getItemId());

        // 2. 插入
        MesProRouteProductDO routeProduct = BeanUtils.toBean(createReqVO, MesProRouteProductDO.class);
        routeProductMapper.insert(routeProduct);
        return routeProduct.getId();
    }

    private MesProRouteVersionDO resolveDraftCandidateVersion(Long routeVersionId, Long routeId) {
        if (routeVersionId == null) {
            return null;
        }
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(routeVersionId);
        if (routeVersion != null
                && Objects.equals(routeVersion.getRouteId(), routeId)
                && Boolean.FALSE.equals(routeVersion.getActive())
                && MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT.equals(routeVersion.getLifecycleStatus())) {
            return routeVersion;
        }
        return null;
    }

    private Map<String, Object> buildProductSnapshot(MesProRouteProductSaveReqVO reqVO) {
        Map<String, Object> product = new LinkedHashMap<>();
        product.put("routeId", reqVO.getRouteId());
        product.put("itemId", reqVO.getItemId());
        product.put("quantity", reqVO.getQuantity());
        product.put("productionTime", reqVO.getProductionTime());
        product.put("timeUnitType", reqVO.getTimeUnitType());
        product.put("remark", reqVO.getRemark());
        Map<String, Object> keyed = new LinkedHashMap<>();
        keyed.put(String.valueOf(reqVO.getItemId()), product);
        return keyed;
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
    @Transactional(readOnly = true)
    public MesProRouteProductBindFromWorkOrdersRespVO previewBindFromWorkOrders(Long routeId) {
        return buildBindFromWorkOrdersResult(routeId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteProductBindFromWorkOrdersRespVO bindFromWorkOrders(Long routeId) {
        return buildBindFromWorkOrdersResult(routeId, true);
    }

    private MesProRouteProductBindFromWorkOrdersRespVO buildBindFromWorkOrdersResult(Long routeId,
                                                                                     boolean createMissing) {
        MesProRouteDO route = routeMapper.selectById(routeId);
        if (route == null) {
            throw exception(PRO_ROUTE_NOT_EXISTS);
        }
        String routeName = StrUtil.trim(route.getName());
        if (StrUtil.isBlank(routeName)) {
            throw exception(PRO_ROUTE_PRODUCT_ROUTE_NAME_EMPTY);
        }

        List<MesProWorkOrderDO> workOrders = workOrderMapper.selectListAll();
        if (CollUtil.isEmpty(workOrders)) {
            throw exception(PRO_ROUTE_PRODUCT_WORK_ORDER_MATCH_EMPTY, routeName);
        }
        List<Long> workOrderProductIds = workOrders.stream()
                .map(MesProWorkOrderDO::getProductId)
                .filter(ObjUtil::isNotNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(workOrderProductIds)) {
            throw exception(PRO_ROUTE_PRODUCT_WORK_ORDER_MATCH_EMPTY, routeName);
        }
        List<MesMdItemDO> workOrderProducts = itemMapper.selectListByIds(workOrderProductIds);
        Map<Long, MesMdItemDO> matchedItemMap = workOrderProducts.stream()
                .filter(item -> StrUtil.equals(StrUtil.trim(item.getName()), routeName))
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
        Set<Long> conflictItemIds = existingBindings.stream()
                .filter(binding -> ObjUtil.notEqual(binding.getRouteId(), routeId))
                .map(MesProRouteProductDO::getItemId)
                .distinct()
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<MesMdItemDO> creatableItems = matchedItemMap.values().stream()
                .filter(item -> !existingCurrentRouteItemIds.contains(item.getId()))
                .filter(item -> !conflictItemIds.contains(item.getId()))
                .toList();
        if (createMissing) {
            for (MesMdItemDO item : creatableItems) {
                routeProductMapper.insert(buildAutoRouteProduct(routeId, item));
            }
        }

        List<String> existingItemCodes = matchedItemMap.values().stream()
                .filter(item -> existingCurrentRouteItemIds.contains(item.getId()))
                .map(MesMdItemDO::getCode)
                .toList();
        List<String> conflictItemCodes = matchedItemMap.values().stream()
                .filter(item -> conflictItemIds.contains(item.getId()))
                .map(MesMdItemDO::getCode)
                .toList();

        return MesProRouteProductBindFromWorkOrdersRespVO.builder()
                .routeId(routeId)
                .routeName(routeName)
                .matchedCount(matchedItemMap.size())
                .existingCount(existingItemCodes.size())
                .createdCount(creatableItems.size())
                .conflictCount(conflictItemCodes.size())
                .itemCodes(matchedItemMap.values().stream().map(MesMdItemDO::getCode).toList())
                .creatableItemCodes(creatableItems.stream().map(MesMdItemDO::getCode).toList())
                .existingItemCodes(existingItemCodes)
                .conflictItemCodes(conflictItemCodes)
                .build();
    }

    private MesProRouteProductDO buildAutoRouteProduct(Long routeId, MesMdItemDO item) {
        return MesProRouteProductDO.builder()
                .routeId(routeId)
                .itemId(item.getId())
                .quantity(1)
                .productionTime(BigDecimal.ONE)
                .timeUnitType("MINUTE")
                .remark("生产订单自动补齐")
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
