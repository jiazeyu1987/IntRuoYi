package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.version.MesProRouteVersionBlockerRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.version.MesProRouteVersionCreateReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_ACTIVE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_CONFLICT;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_SNAPSHOT_INCOMPLETE;

/**
 * 工艺路线版本候选工作流 Service 实现。
 */
@Service
@Validated
public class MesProRouteVersionWorkflowServiceImpl implements MesProRouteVersionWorkflowService {

    private static final String SNAPSHOT_CONFIGS_KEY = "configSnapshots";
    private static final Set<String> REQUIRED_CONFIG_SNAPSHOT_KEYS =
            Set.of("flowGraph", "products", "scheduleConfigs", "batchUseConfigs");

    @Resource
    private MesProRouteVersionMapper routeVersionMapper;

    @Override
    public List<MesProRouteVersionDO> listByRouteId(Long routeId) {
        return routeVersionMapper.selectListByRouteId(routeId);
    }

    @Override
    public MesProRouteVersionDO getVersion(Long id) {
        MesProRouteVersionDO version = routeVersionMapper.selectById(id);
        if (version == null) {
            throw exception(PRO_ROUTE_VERSION_NOT_EXISTS, id);
        }
        return version;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteVersionDO createCandidate(MesProRouteVersionCreateReqVO reqVO) {
        MesProRouteVersionDO active = routeVersionMapper.selectActiveByRouteId(reqVO.getRouteId());
        if (active == null) {
            throw exception(PRO_ROUTE_VERSION_ACTIVE_NOT_EXISTS, reqVO.getRouteId());
        }
        if (reqVO.getSourceRouteVersionId() != null
                && !Objects.equals(reqVO.getSourceRouteVersionId(), active.getId())) {
            throw exception(PRO_ROUTE_VERSION_CONFLICT,
                    reqVO.getRouteId(), reqVO.getSourceRouteVersionId(), active.getId());
        }
        if (StrUtil.isBlank(active.getRouteSnapshotJson())) {
            throw exception(PRO_ROUTE_VERSION_SNAPSHOT_INCOMPLETE, active.getId());
        }
        MesProRouteVersionDO candidate = MesProRouteVersionDO.builder()
                .routeId(reqVO.getRouteId())
                .versionNo(nextVersionNo(reqVO.getRouteId()))
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .sourceRouteVersionId(active.getId())
                .routeSnapshotJson(active.getRouteSnapshotJson())
                .changeSummaryJson(buildChangeSummary(reqVO.getChangeReason()))
                .remark("工艺路线候选版本，发布后生效")
                .build();
        routeVersionMapper.insert(candidate);
        return candidate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteVersionDO submitCandidate(Long id) {
        MesProRouteVersionDO candidate = getVersion(id);
        if (Boolean.TRUE.equals(candidate.getActive())
                || !MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT.equals(candidate.getLifecycleStatus())) {
            throw exception(PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE,
                    candidate.getId(), candidate.getLifecycleStatus());
        }
        MesProRouteVersionBlockerRespVO blockers = getPublishBlockers(id);
        if (!Boolean.TRUE.equals(blockers.getPublishable())) {
            throw exception(PRO_ROUTE_VERSION_SNAPSHOT_INCOMPLETE, candidate.getId());
        }
        MesProRouteVersionDO update = new MesProRouteVersionDO();
        update.setId(candidate.getId());
        update.setLifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_READY_TO_PUBLISH);
        update.setSubmittedTime(LocalDateTime.now());
        routeVersionMapper.updateById(update);
        candidate.setLifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_READY_TO_PUBLISH);
        candidate.setSubmittedTime(update.getSubmittedTime());
        return candidate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteVersionDO cancelCandidate(Long id) {
        MesProRouteVersionDO candidate = getVersion(id);
        if (Boolean.TRUE.equals(candidate.getActive())
                || !(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT.equals(candidate.getLifecycleStatus())
                || MesProRouteVersionLifecycleServiceImpl.STATUS_READY_TO_PUBLISH.equals(candidate.getLifecycleStatus()))) {
            throw exception(PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE,
                    candidate.getId(), candidate.getLifecycleStatus());
        }
        MesProRouteVersionDO update = new MesProRouteVersionDO();
        update.setId(candidate.getId());
        update.setLifecycleStatus("CANCELLED");
        routeVersionMapper.updateById(update);
        candidate.setLifecycleStatus("CANCELLED");
        return candidate;
    }

    @Override
    public MesProRouteVersionBlockerRespVO getPublishBlockers(Long id) {
        MesProRouteVersionDO candidate = getVersion(id);
        List<String> blockers = new ArrayList<>();
        if (Boolean.TRUE.equals(candidate.getActive())) {
            blockers.add("candidate is already active");
        }
        if (!(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT.equals(candidate.getLifecycleStatus())
                || MesProRouteVersionLifecycleServiceImpl.STATUS_READY_TO_PUBLISH.equals(candidate.getLifecycleStatus()))) {
            blockers.add("candidate status is not publishable: " + candidate.getLifecycleStatus());
        }
        MesProRouteVersionDO active = routeVersionMapper.selectActiveByRouteId(candidate.getRouteId());
        if (active == null) {
            blockers.add("active route version does not exist");
        } else if (!Objects.equals(candidate.getSourceRouteVersionId(), active.getId())) {
            blockers.add("source active version drifted");
        }
        if (!hasCompleteConfigSnapshot(candidate.getRouteSnapshotJson())) {
            blockers.add("route version snapshot is incomplete");
        }
        MesProRouteVersionBlockerRespVO respVO = new MesProRouteVersionBlockerRespVO();
        respVO.setRouteVersionId(candidate.getId());
        respVO.setBlockers(blockers);
        respVO.setPublishable(blockers.isEmpty());
        return respVO;
    }

    private String nextVersionNo(Long routeId) {
        String maxVersionNo = routeVersionMapper.selectMaxVersionNoByRouteId(routeId);
        if (StrUtil.isBlank(maxVersionNo)) {
            return "V1";
        }
        String normalized = maxVersionNo.trim().toUpperCase();
        if (!normalized.matches("V\\d+")) {
            throw exception(PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE, routeId, maxVersionNo);
        }
        return "V" + (Integer.parseInt(normalized.substring(1)) + 1);
    }

    private String buildChangeSummary(String changeReason) {
        JSONObject summary = new JSONObject(true);
        summary.put("changeReason", StrUtil.blankToDefault(changeReason, "工艺路线候选版本"));
        return summary.toJSONString();
    }

    private boolean hasCompleteConfigSnapshot(String routeSnapshotJson) {
        if (StrUtil.isBlank(routeSnapshotJson)) {
            return false;
        }
        JSONObject snapshot = JSON.parseObject(routeSnapshotJson);
        if (snapshot == null || snapshot.isEmpty()) {
            return false;
        }
        JSONObject configSnapshots = snapshot.getJSONObject(SNAPSHOT_CONFIGS_KEY);
        return configSnapshots != null && configSnapshots.keySet().containsAll(REQUIRED_CONFIG_SNAPSHOT_KEYS);
    }

}
