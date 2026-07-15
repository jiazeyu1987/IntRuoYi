package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_ACTIVE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_CONFLICT;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_SNAPSHOT_INCOMPLETE;

@Service
public class MesProRouteVersionLifecycleServiceImpl implements MesProRouteVersionLifecycleService {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_READY_TO_PUBLISH = "READY_TO_PUBLISH";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_SUPERSEDED = "SUPERSEDED";

    private static final Set<String> PUBLISHABLE_STATUSES = Set.of(STATUS_DRAFT, STATUS_READY_TO_PUBLISH);
    private static final Set<String> REQUIRED_CONFIG_SNAPSHOT_KEYS =
            Set.of("flowGraph", "products", "scheduleConfigs", "batchUseConfigs");
    private static final String SNAPSHOT_CONFIGS_KEY = "configSnapshots";

    @Resource
    private MesProRouteVersionMapper routeVersionMapper;
    @Resource
    private MesProRouteVersionPublishProjectionServiceImpl publishProjectionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteVersionDO publishCandidate(Long candidateRouteVersionId) {
        MesProRouteVersionDO candidate = routeVersionMapper.selectById(candidateRouteVersionId);
        if (candidate == null) {
            throw exception(PRO_ROUTE_VERSION_NOT_EXISTS, candidateRouteVersionId);
        }
        if (Boolean.TRUE.equals(candidate.getActive())
                || !PUBLISHABLE_STATUSES.contains(candidate.getLifecycleStatus())) {
            throw exception(PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE,
                    candidate.getId(), candidate.getLifecycleStatus());
        }
        if (StrUtil.isBlank(candidate.getRouteSnapshotJson()) || !hasCompleteConfigSnapshot(candidate.getRouteSnapshotJson())) {
            throw exception(PRO_ROUTE_VERSION_SNAPSHOT_INCOMPLETE, candidate.getId());
        }
        MesProRouteVersionDO active = routeVersionMapper.selectActiveByRouteId(candidate.getRouteId());
        if (active == null) {
            throw exception(PRO_ROUTE_VERSION_ACTIVE_NOT_EXISTS, candidate.getRouteId());
        }
        if (!Objects.equals(candidate.getSourceRouteVersionId(), active.getId())) {
            throw exception(PRO_ROUTE_VERSION_CONFLICT,
                    candidate.getRouteId(), candidate.getSourceRouteVersionId(), active.getId());
        }

        publishProjectionService.projectCandidate(candidate);

        MesProRouteVersionDO superseded = new MesProRouteVersionDO();
        superseded.setId(active.getId());
        superseded.setActive(Boolean.FALSE);
        superseded.setLifecycleStatus(STATUS_SUPERSEDED);
        routeVersionMapper.updateById(superseded);

        LocalDateTime publishedTime = LocalDateTime.now();
        MesProRouteVersionDO published = new MesProRouteVersionDO();
        published.setId(candidate.getId());
        published.setActive(Boolean.TRUE);
        published.setLifecycleStatus(STATUS_ACTIVE);
        published.setPublishedTime(publishedTime);
        routeVersionMapper.updateById(published);

        candidate.setActive(Boolean.TRUE);
        candidate.setLifecycleStatus(STATUS_ACTIVE);
        candidate.setPublishedTime(publishedTime);
        return candidate;
    }

    private boolean hasCompleteConfigSnapshot(String routeSnapshotJson) {
        JSONObject snapshot = JSON.parseObject(routeSnapshotJson);
        if (snapshot == null || snapshot.isEmpty()) {
            return false;
        }
        JSONObject configSnapshots = snapshot.getJSONObject(SNAPSHOT_CONFIGS_KEY);
        if (configSnapshots == null || configSnapshots.isEmpty()) {
            return false;
        }
        return configSnapshots.keySet().containsAll(REQUIRED_CONFIG_SNAPSHOT_KEYS);
    }
}
