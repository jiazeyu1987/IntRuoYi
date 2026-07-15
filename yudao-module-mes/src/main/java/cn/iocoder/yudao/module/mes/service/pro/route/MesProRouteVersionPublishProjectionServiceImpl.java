package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessFlowBoundaryEdgeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessFlowEdgeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessFlowLayoutDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessFlowBoundaryEdgeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessFlowEdgeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessFlowLayoutMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Projects a publishable route-version snapshot back into the live route tables.
 */
@Service
public class MesProRouteVersionPublishProjectionServiceImpl {

    private static final String SNAPSHOT_CONFIGS_KEY = "configSnapshots";
    private static final String FLOW_GRAPH_KEY = "flowGraph";
    private static final String PRODUCTS_KEY = "products";
    private static final String SCHEDULE_CONFIGS_KEY = "scheduleConfigs";
    private static final String BATCH_USE_CONFIGS_KEY = "batchUseConfigs";
    private static final String BATCH_USE_TYPE = "BATCH";

    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProRouteProcessFlowEdgeMapper flowEdgeMapper;
    @Resource
    private MesProRouteProcessFlowBoundaryEdgeMapper boundaryEdgeMapper;
    @Resource
    private MesProRouteProcessFlowLayoutMapper flowLayoutMapper;
    @Resource
    private MesProRouteProductMapper routeProductMapper;
    @Resource
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Resource
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesMdItemMapper itemMapper;

    @Transactional(rollbackFor = Exception.class)
    public void projectCandidate(MesProRouteVersionDO candidate) {
        JSONObject snapshot = parseSnapshot(candidate);
        Long routeId = requireRouteId(candidate);
        JSONObject configSnapshots = requireObject(snapshot, SNAPSHOT_CONFIGS_KEY);
        JSONObject flowGraph = requireObject(configSnapshots, FLOW_GRAPH_KEY);

        updateRoute(routeId, snapshot);
        RouteProcessProjection routeProcesses = projectProcesses(routeId, flowGraph);
        projectFlowEdges(routeId, flowGraph, routeProcesses);
        projectBoundaryEdges(routeId, flowGraph, routeProcesses);
        projectLayouts(routeId, flowGraph, routeProcesses);
        projectProducts(routeId, configSnapshots.get(PRODUCTS_KEY));
        projectScheduleConfigs(candidate.getId(), configSnapshots.get(SCHEDULE_CONFIGS_KEY), routeProcesses);
        projectBatchUseConfigs(routeId, configSnapshots.getJSONArray(BATCH_USE_CONFIGS_KEY), routeProcesses);
    }

    private JSONObject parseSnapshot(MesProRouteVersionDO candidate) {
        if (candidate == null || StrUtil.isBlank(candidate.getRouteSnapshotJson())) {
            throw new IllegalArgumentException("route version snapshot is required");
        }
        return JSONObject.parseObject(candidate.getRouteSnapshotJson());
    }

    private Long requireRouteId(MesProRouteVersionDO candidate) {
        if (candidate == null || candidate.getRouteId() == null) {
            throw new IllegalArgumentException("route id is required");
        }
        return candidate.getRouteId();
    }

    private JSONObject requireObject(JSONObject parent, String key) {
        JSONObject value = parent.getJSONObject(key);
        if (value == null) {
            throw new IllegalArgumentException("route snapshot missing " + key);
        }
        return value;
    }

    private void updateRoute(Long routeId, JSONObject snapshot) {
        routeMapper.updateById(MesProRouteDO.builder()
                .id(routeId)
                .code(requireText(snapshot, "routeCode"))
                .name(requireText(snapshot, "routeName"))
                .status(snapshot.getInteger("status"))
                .build());
    }

    private RouteProcessProjection projectProcesses(Long routeId, JSONObject flowGraph) {
        routeProcessMapper.deleteByRouteId(routeId);
        JSONArray nodes = flowGraph.getJSONArray("nodes");
        List<JSONObject> processSnapshots = nodes == null || nodes.isEmpty()
                ? buildProcessSnapshotsFromCurrentRoute(routeId, flowGraph)
                : nodes.stream().map(JSONObject.class::cast).toList();
        Map<Integer, MesProRouteProcessDO> routeProcessBySort = new LinkedHashMap<>();
        Map<Long, MesProRouteProcessDO> routeProcessByOriginalId = new LinkedHashMap<>();
        processSnapshots.stream()
                .sorted(Comparator.comparing(node -> node.getInteger("sort")))
                .forEach(node -> {
                    Integer sort = node.getInteger("sort");
                    MesProProcessDO process = requireProcess(node);
                    MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                            .routeId(routeId)
                            .processId(process.getId())
                            .sort(sort)
                            .build();
                    routeProcessMapper.insert(routeProcess);
                    routeProcessBySort.put(sort, routeProcess);
                    Long originalRouteProcessId = node.getLong("routeProcessId");
                    if (originalRouteProcessId != null) {
                        routeProcessByOriginalId.put(originalRouteProcessId, routeProcess);
                    }
                    Long clientRouteProcessId = node.getLong("clientRouteProcessId");
                    if (clientRouteProcessId != null) {
                        routeProcessByOriginalId.put(clientRouteProcessId, routeProcess);
                    }
                });
        return new RouteProcessProjection(routeProcessBySort, routeProcessByOriginalId);
    }

    private List<JSONObject> buildProcessSnapshotsFromCurrentRoute(Long routeId, JSONObject flowGraph) {
        List<MesProRouteProcessDO> currentProcesses = routeProcessMapper.selectListByRouteId(routeId);
        Set<Long> deletedRouteProcessIds = new HashSet<>();
        JSONArray deletes = flowGraph.getJSONArray("routeProcessDeletes");
        if (deletes != null) {
            for (Object value : deletes) {
                if (value != null) {
                    deletedRouteProcessIds.add(Long.valueOf(String.valueOf(value)));
                }
            }
        }
        Map<Long, JSONObject> snapshots = new LinkedHashMap<>();
        for (MesProRouteProcessDO process : currentProcesses) {
            if (process.getId() == null || deletedRouteProcessIds.contains(process.getId())) {
                continue;
            }
            JSONObject snapshot = new JSONObject(true);
            snapshot.put("routeProcessId", process.getId());
            snapshot.put("processId", process.getProcessId());
            snapshot.put("sort", process.getSort());
            snapshot.put("linkType", process.getLinkType());
            snapshot.put("prepareTime", process.getPrepareTime());
            snapshot.put("waitTime", process.getWaitTime());
            snapshot.put("colorCode", process.getColorCode());
            snapshot.put("keyFlag", process.getKeyFlag());
            snapshot.put("checkFlag", process.getCheckFlag());
            snapshot.put("remark", process.getRemark());
            snapshots.put(process.getId(), snapshot);
        }
        JSONArray creates = flowGraph.getJSONArray("routeProcessCreates");
        if (creates != null) {
            creates.stream().map(JSONObject.class::cast).forEach(create -> {
                JSONObject snapshot = new JSONObject(true);
                snapshot.putAll(create);
                snapshot.put("clientRouteProcessId", create.getLong("clientRouteProcessId"));
                snapshots.put(create.getLong("clientRouteProcessId"), snapshot);
            });
        }
        if (snapshots.isEmpty()) {
            throw new IllegalArgumentException("flowGraph nodes are required");
        }
        return snapshots.values().stream()
                .sorted(Comparator.comparing(snapshot -> snapshot.getInteger("sort")))
                .toList();
    }

    private MesProProcessDO requireProcess(JSONObject node) {
        Long processId = node.getLong("processId");
        if (processId != null) {
            return MesProProcessDO.builder().id(processId).build();
        }
        String processName = requireText(node, "processName");
        MesProProcessDO process = processMapper.selectByName(processName);
        if (process == null || process.getId() == null) {
            throw new IllegalArgumentException("process does not exist: " + processName);
        }
        return process;
    }

    private void projectFlowEdges(Long routeId, JSONObject flowGraph,
                                  RouteProcessProjection routeProcesses) {
        flowEdgeMapper.deleteByRouteId(routeId);
        JSONArray edges = flowGraph.getJSONArray("edges");
        if (edges == null) {
            return;
        }
        Long graphVersion = flowGraph.getLong("graphVersion");
        edges.stream()
                .map(JSONObject.class::cast)
                .sorted(Comparator.comparing(edge -> edge.getInteger("sort")))
                .forEach(edge -> flowEdgeMapper.insert(MesProRouteProcessFlowEdgeDO.builder()
                        .routeId(routeId)
                        .graphVersion(graphVersion)
                        .sourceRouteProcessId(requireRouteProcess(routeProcesses, edge, "sourceSort", "sourceRouteProcessId").getId())
                        .targetRouteProcessId(requireRouteProcess(routeProcesses, edge, "targetSort", "targetRouteProcessId").getId())
                        .relationType(requireText(edge, "relationType"))
                        .sort(edge.getInteger("sort"))
                        .build()));
    }

    private void projectBoundaryEdges(Long routeId, JSONObject flowGraph, RouteProcessProjection routeProcesses) {
        boundaryEdgeMapper.deleteByRouteId(routeId);
        JSONArray boundaryEdges = flowGraph.getJSONArray("boundaryEdges");
        if (boundaryEdges == null) {
            return;
        }
        Long graphVersion = flowGraph.getLong("graphVersion");
        for (int index = 0; index < boundaryEdges.size(); index++) {
            JSONObject edge = boundaryEdges.getJSONObject(index);
            boundaryEdgeMapper.insert(MesProRouteProcessFlowBoundaryEdgeDO.builder()
                    .routeId(routeId)
                    .graphVersion(graphVersion)
                    .boundaryType(requireText(edge, "boundaryType"))
                    .routeProcessId(requireRouteProcess(routeProcesses, edge, "routeProcessSort", "routeProcessId").getId())
                    .sort(edge.getInteger("sort") == null ? index + 1 : edge.getInteger("sort"))
                    .build());
        }
    }

    private void projectLayouts(Long routeId, JSONObject flowGraph, RouteProcessProjection routeProcesses) {
        flowLayoutMapper.deleteByRouteId(routeId);
        JSONArray layouts = flowGraph.getJSONArray("layouts");
        if (layouts == null) {
            return;
        }
        Long graphVersion = flowGraph.getLong("graphVersion");
        layouts.stream()
                .map(JSONObject.class::cast)
                .forEach(layout -> flowLayoutMapper.insert(MesProRouteProcessFlowLayoutDO.builder()
                        .routeId(routeId)
                        .routeProcessId(requireRouteProcess(routeProcesses, layout, "routeProcessSort", "routeProcessId").getId())
                        .x(layout.getInteger("x"))
                        .y(layout.getInteger("y"))
                        .width(layout.getInteger("width"))
                        .height(layout.getInteger("height"))
                        .graphVersion(graphVersion)
                        .build()));
    }

    private void projectProducts(Long routeId, Object productSnapshot) {
        routeProductMapper.deleteByRouteId(routeId);
        if (productSnapshot == null) {
            return;
        }
        if (productSnapshot instanceof JSONObject productsByKey) {
            for (Object value : productsByKey.values()) {
                JSONObject product = (JSONObject) value;
                Long itemId = product.getLong("itemId");
                if (itemId == null) {
                    throw new IllegalArgumentException("product item id is required");
                }
                routeProductMapper.insert(MesProRouteProductDO.builder()
                        .routeId(routeId)
                        .itemId(itemId)
                        .quantity(product.getInteger("quantity"))
                        .productionTime(product.getBigDecimal("productionTime"))
                        .timeUnitType(product.getString("timeUnitType"))
                        .remark(product.getString("remark"))
                        .build());
            }
            return;
        }
        for (Object value : (JSONArray) productSnapshot) {
            String productName = String.valueOf(value);
            List<MesMdItemDO> products = itemMapper.selectListByName(productName);
            if (products == null || products.isEmpty() || products.get(0).getId() == null) {
                throw new IllegalArgumentException("product does not exist: " + productName);
            }
            routeProductMapper.insert(MesProRouteProductDO.builder()
                    .routeId(routeId)
                    .itemId(products.get(0).getId())
                    .build());
        }
    }

    private void projectScheduleConfigs(Long routeVersionId, Object configSnapshot,
                                        RouteProcessProjection routeProcesses) {
        routeScheduleConfigMapper.deleteByRouteVersionId(routeVersionId);
        if (configSnapshot == null) {
            return;
        }
        if (configSnapshot instanceof JSONObject configsByRouteProcessId) {
            for (Map.Entry<String, Object> entry : configsByRouteProcessId.entrySet()) {
                JSONObject config = (JSONObject) entry.getValue();
                if (config.getLong("routeProcessId") == null) {
                    config.put("routeProcessId", Long.valueOf(entry.getKey()));
                }
                insertScheduleConfig(routeVersionId, config, routeProcesses);
            }
            return;
        }
        JSONArray configs = (JSONArray) configSnapshot;
        for (Object value : configs) {
            insertScheduleConfig(routeVersionId, (JSONObject) value, routeProcesses);
        }
    }

    private void insertScheduleConfig(Long routeVersionId, JSONObject config,
                                      RouteProcessProjection routeProcesses) {
        MesProRouteProcessDO routeProcess = requireConfigRouteProcess(config, routeProcesses);
        routeScheduleConfigMapper.insert(MesProRouteScheduleConfigDO.builder()
                .routeVersionId(routeVersionId)
                .routeProcessId(routeProcess.getId())
                .capacityMode(requireText(config, "capacityMode"))
                .hourlyCapacity(config.getBigDecimal("hourlyCapacity"))
                .infiniteDurationQuantityFactor(config.getBigDecimal("infiniteDurationQuantityFactor"))
                .infiniteDurationBaseMinutes(config.getBigDecimal("infiniteDurationBaseMinutes"))
                .nightShiftEnabled(config.getBoolean("nightShiftEnabled"))
                .calendarRuleId(config.getLong("calendarRuleId"))
                .configVersion(config.getString("configVersion"))
                .remark(config.getString("remark"))
                .build());
    }

    private void projectBatchUseConfigs(Long routeId, JSONArray configs,
                                        RouteProcessProjection routeProcesses) {
        routeFlowConfigMapper.deleteByRouteIdAndUseType(routeId, BATCH_USE_TYPE);
        routeFlowProcessConfigMapper.deleteByRouteIdAndUseType(routeId, BATCH_USE_TYPE);
        routeFlowProcessBatchRecordMapper.deleteByRouteIdAndUseType(routeId, BATCH_USE_TYPE);
        if (configs == null || configs.isEmpty()) {
            return;
        }
        MesProRouteFlowConfigDO flowConfig = MesProRouteFlowConfigDO.builder()
                .routeId(routeId)
                .useType(BATCH_USE_TYPE)
                .enabled(Boolean.TRUE)
                .build();
        routeFlowConfigMapper.insert(flowConfig);
        configs.stream()
                .map(JSONObject.class::cast)
                .forEach(config -> projectBatchUseConfig(routeId, flowConfig, config, routeProcesses));
    }

    private void projectBatchUseConfig(Long routeId, MesProRouteFlowConfigDO flowConfig, JSONObject config,
                                       RouteProcessProjection routeProcesses) {
        MesProRouteProcessDO routeProcess = requireConfigRouteProcess(config, routeProcesses);
        MesProRouteFlowProcessConfigDO processConfig = MesProRouteFlowProcessConfigDO.builder()
                .routeFlowConfigId(flowConfig.getId())
                .routeId(routeId)
                .routeProcessId(routeProcess.getId())
                .useType(BATCH_USE_TYPE)
                .enabled(config.getBoolean("enabled"))
                .executionMode(requireText(config, "executionMode"))
                .productionQuantityFactor(config.getBigDecimal("productionQuantityFactor"))
                .batchRecordReportId(config.getString("reportId"))
                .build();
        routeFlowProcessConfigMapper.insert(processConfig);
        routeFlowProcessBatchRecordMapper.insert(MesProRouteFlowProcessBatchRecordDO.builder()
                .routeFlowProcessConfigId(processConfig.getId())
                .routeId(routeId)
                .routeProcessId(routeProcess.getId())
                .useType(BATCH_USE_TYPE)
                .batchRecordReportId(config.getString("reportId"))
                .batchRecordDefinitionId(config.getLong("batchRecordDefinitionId"))
                .batchRecordVersionId(config.getLong("batchRecordVersionId"))
                .formSlotType(config.getString("formSlotType"))
                .reportSort(config.getInteger("reportSort"))
                .build());
    }

    private MesProRouteProcessDO requireConfigRouteProcess(JSONObject config,
                                                           RouteProcessProjection routeProcesses) {
        Integer sort = config.getInteger("sort");
        if (sort != null && routeProcesses.bySort().containsKey(sort)) {
            return routeProcesses.bySort().get(sort);
        }
        Long routeProcessId = config.getLong("routeProcessId");
        if (routeProcessId != null && routeProcesses.byOriginalId().containsKey(routeProcessId)) {
            return routeProcesses.byOriginalId().get(routeProcessId);
        }
        String processName = requireText(config, "processName");
        return routeProcesses.bySort().values().stream()
                .filter(routeProcess -> {
                    MesProProcessDO process = processMapper.selectByName(processName);
                    return process != null && process.getId() != null
                            && process.getId().equals(routeProcess.getProcessId());
                })
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("batch config process does not exist: " + processName));
    }

    private MesProRouteProcessDO requireRouteProcess(RouteProcessProjection routeProcesses, JSONObject object,
                                                     String sortKey, String idKey) {
        Integer sort = object.getInteger(sortKey);
        if (sort != null) {
            return requireRouteProcessBySort(routeProcesses.bySort(), sort);
        }
        Long routeProcessId = object.getLong(idKey);
        MesProRouteProcessDO routeProcess = routeProcessId == null ? null : routeProcesses.byOriginalId().get(routeProcessId);
        if (routeProcess == null || routeProcess.getId() == null) {
            throw new IllegalArgumentException("route process id does not exist: " + routeProcessId);
        }
        return routeProcess;
    }

    private MesProRouteProcessDO requireRouteProcessBySort(Map<Integer, MesProRouteProcessDO> routeProcessBySort, Integer sort) {
        MesProRouteProcessDO routeProcess = routeProcessBySort.get(sort);
        if (routeProcess == null || routeProcess.getId() == null) {
            throw new IllegalArgumentException("route process sort does not exist: " + sort);
        }
        return routeProcess;
    }

    private String requireText(JSONObject object, String key) {
        String value = object.getString(key);
        if (StrUtil.isBlank(value)) {
            throw new IllegalArgumentException("route snapshot missing " + key);
        }
        return value;
    }

    @SuppressWarnings("unused")
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper() {
        return routeScheduleConfigMapper;
    }

    private record RouteProcessProjection(Map<Integer, MesProRouteProcessDO> bySort,
                                          Map<Long, MesProRouteProcessDO> byOriginalId) {
    }
}
