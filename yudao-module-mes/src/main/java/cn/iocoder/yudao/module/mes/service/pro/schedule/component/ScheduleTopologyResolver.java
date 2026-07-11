package cn.iocoder.yudao.module.mes.service.pro.schedule.component;

import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 排产路线拓扑解析器。
 */
@Component
public class ScheduleTopologyResolver {

    public List<MesProRouteProcessDO> orderRouteProcessesByDependency(
            MesProScheduleOrderDO scheduleOrder,
            Long workOrderId,
            List<MesProScheduleOrderProcessDO> snapshotProcesses,
            List<MesProRouteProcessDO> routeProcesses) {
        String topologyValidationError = validateRouteProcessTopologySnapshot(
                scheduleOrder, workOrderId, snapshotProcesses, routeProcesses);
        if (topologyValidationError != null) {
            throw new IllegalStateException(topologyValidationError);
        }
        Map<Long, MesProScheduleOrderProcessDO> snapshotMap =
                safeList(snapshotProcesses).stream()
                        .collect(Collectors.toMap(MesProScheduleOrderProcessDO::getRouteProcessId,
                                item -> item, (left, right) -> left, LinkedHashMap::new));
        Map<Long, MesProRouteProcessDO> routeProcessMap = safeList(routeProcesses).stream()
                .collect(Collectors.toMap(MesProRouteProcessDO::getId,
                        item -> item, (left, right) -> left, LinkedHashMap::new));
        List<MesProScheduleOrderProcessDO> roots = snapshotMap.values().stream()
                .filter(item -> Boolean.TRUE.equals(item.getRootProcessFlag()))
                .filter(item -> item.getPredecessorRouteProcessId() == null)
                .toList();
        if (roots.size() != 1 || snapshotMap.size() != routeProcessMap.size()) {
            throw new IllegalStateException("排产工序拓扑快照无效，scheduleOrderId=" + scheduleOrder.getId());
        }
        Map<Long, List<MesProScheduleOrderProcessDO>> children = snapshotMap.values().stream()
                .filter(item -> item.getPredecessorRouteProcessId() != null)
                .collect(Collectors.groupingBy(MesProScheduleOrderProcessDO::getPredecessorRouteProcessId,
                        LinkedHashMap::new, Collectors.toList()));
        List<MesProRouteProcessDO> ordered = new ArrayList<>();
        Queue<Long> pending = new ArrayDeque<>();
        pending.add(roots.get(0).getRouteProcessId());
        while (!pending.isEmpty()) {
            Long routeProcessId = pending.remove();
            MesProRouteProcessDO routeProcess = routeProcessMap.get(routeProcessId);
            if (routeProcess == null) {
                throw new IllegalStateException("排产拓扑引用不存在的路线工序，routeProcessId=" + routeProcessId);
            }
            ordered.add(routeProcess);
            children.getOrDefault(routeProcessId, Collections.emptyList()).stream()
                    .sorted(Comparator.comparing(MesProScheduleOrderProcessDO::getSort,
                            Comparator.nullsLast(Integer::compareTo)))
                    .map(MesProScheduleOrderProcessDO::getRouteProcessId)
                    .forEach(pending::add);
        }
        if (ordered.size() != routeProcesses.size()) {
            throw new IllegalStateException("排产工序拓扑快照存在断点或循环，scheduleOrderId=" + scheduleOrder.getId());
        }
        return ordered;
    }

    public String validateRouteProcessTopologySnapshot(
            MesProScheduleOrderDO scheduleOrder,
            Long workOrderId,
            List<MesProScheduleOrderProcessDO> snapshotProcesses,
            List<MesProRouteProcessDO> routeProcesses) {
        if (scheduleOrder == null) {
            return "工单缺少排产快照，workOrderId=" + workOrderId;
        }
        Set<Long> routeProcessIds = safeList(routeProcesses).stream()
                .map(MesProRouteProcessDO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> snapshotRouteProcessIds = safeList(snapshotProcesses).stream()
                .map(MesProScheduleOrderProcessDO::getRouteProcessId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (routeProcessIds.size() != safeList(routeProcesses).size()
                || snapshotRouteProcessIds.size() != safeList(snapshotProcesses).size()
                || !routeProcessIds.equals(snapshotRouteProcessIds)) {
            return "排产工序拓扑快照无效，scheduleOrderId=" + scheduleOrder.getId();
        }
        List<MesProScheduleOrderProcessDO> roots = safeList(snapshotProcesses).stream()
                .filter(item -> Boolean.TRUE.equals(item.getRootProcessFlag()))
                .filter(item -> item.getPredecessorRouteProcessId() == null)
                .toList();
        boolean rootFlagsConsistent = safeList(snapshotProcesses).stream().allMatch(item ->
                Boolean.TRUE.equals(item.getRootProcessFlag()) == (item.getPredecessorRouteProcessId() == null));
        if (roots.size() != 1 || !rootFlagsConsistent) {
            return "排产工序拓扑快照无效，scheduleOrderId=" + scheduleOrder.getId();
        }
        for (MesProScheduleOrderProcessDO process : safeList(snapshotProcesses)) {
            Long predecessorRouteProcessId = process.getPredecessorRouteProcessId();
            if (predecessorRouteProcessId != null && !snapshotRouteProcessIds.contains(predecessorRouteProcessId)) {
                return "排产工序直接前置快照不存在，scheduleOrderId="
                        + scheduleOrder.getId() + ", routeProcessId=" + process.getRouteProcessId();
            }
        }
        Map<Long, List<Long>> children = safeList(snapshotProcesses).stream()
                .filter(item -> item.getPredecessorRouteProcessId() != null)
                .collect(Collectors.groupingBy(MesProScheduleOrderProcessDO::getPredecessorRouteProcessId,
                        LinkedHashMap::new,
                        Collectors.mapping(MesProScheduleOrderProcessDO::getRouteProcessId, Collectors.toList())));
        Set<Long> visited = new LinkedHashSet<>();
        Queue<Long> pending = new ArrayDeque<>();
        pending.add(roots.get(0).getRouteProcessId());
        while (!pending.isEmpty()) {
            Long routeProcessId = pending.remove();
            if (!visited.add(routeProcessId)) {
                return "排产工序拓扑快照存在断点或循环，scheduleOrderId=" + scheduleOrder.getId();
            }
            pending.addAll(children.getOrDefault(routeProcessId, Collections.emptyList()));
        }
        if (visited.size() != routeProcessIds.size()) {
            return "排产工序拓扑快照存在断点或循环，scheduleOrderId=" + scheduleOrder.getId();
        }
        return null;
    }

    private static <T> List<T> safeList(List<T> items) {
        return items == null ? Collections.emptyList() : items;
    }

}
