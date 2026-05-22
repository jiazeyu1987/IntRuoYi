package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCellValueVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSaveDraftReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSubmitReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordTemplateDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordTemplateMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordJimuReportGateway;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_DEFAULT_REPORT_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_ROUTE_PROCESS_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SNAPSHOT_SOURCE_UNAVAILABLE;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID;

@Service
public class MesProBatchRecordExecutionServiceImpl implements MesProBatchRecordExecutionService {

    private static final int EXECUTION_STATUS_DRAFT = 0;
    private static final int EXECUTION_STATUS_SUBMITTED = 1;
    private static final int EXECUTION_STATUS_REJECTED = 2;
    private static final List<Integer> ACTIVE_EXECUTION_STATUSES = List.of(
            EXECUTION_STATUS_DRAFT, EXECUTION_STATUS_SUBMITTED, EXECUTION_STATUS_REJECTED);
    private static final String SNAPSHOT_VERSION = "EDHR_EXECUTION_V1";
    private static final DateTimeFormatter EXECUTION_CODE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final String LEGACY_SNAPSHOT_PLACEHOLDER = "{}";

    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordTemplateMapper templateMapper;
    @Resource
    private MesProBatchRecordReportMapper reportMapper;
    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesProBatchRecordExecutionSignatureService executionSignatureService;
    @Resource
    private MesProBatchRecordJimuReportGateway jimuReportGateway;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordExecutionCreateRespVO createBatchRecordExecution(MesProBatchRecordExecutionCreateReqVO reqVO) {
        MesProBatchRecordTemplateDO template = templateMapper.selectById(reqVO.getTemplateId());
        if (template == null) {
            throw exception(PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS);
        }
        MesProWorkOrderDO workOrder = workOrderMapper.selectById(reqVO.getWorkOrderId());
        if (workOrder == null) {
            throw exception(PRO_WORK_ORDER_NOT_EXISTS);
        }
        String batchCode = StrUtil.trim(reqVO.getBatchCode());
        if (StrUtil.isBlank(batchCode)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED);
        }

        MesProBatchRecordExecutionDO execution = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-PENDING-" + System.nanoTime())
                .templateId(template.getId())
                .templateCode(template.getTemplateCode())
                .templateName(template.getTemplateName())
                .workOrderId(workOrder.getId())
                .workOrderCode(workOrder.getCode())
                .batchCode(batchCode)
                .status(EXECUTION_STATUS_DRAFT)
                .sheetLayoutJson(template.getSheetLayoutJson())
                .metaJson(template.getMetaJson())
                .executionSnapshotJson(buildExecutionSnapshot(template))
                .cellValuesJson("[]")
                .remark(null)
                .build();
        executionMapper.insert(execution);

        String executionCode = buildExecutionCode(execution.getId());
        executionMapper.updateById(new MesProBatchRecordExecutionDO()
                .setId(execution.getId())
                .setExecutionCode(executionCode));

        return new MesProBatchRecordExecutionCreateRespVO()
                .setId(execution.getId())
                .setExecutionCode(executionCode)
                .setStatus(EXECUTION_STATUS_DRAFT);
    }

    @Override
    public PageResult<MesProBatchRecordExecutionRespVO> getBatchRecordExecutionPage(MesProBatchRecordExecutionPageReqVO pageReqVO) {
        ActiveContextFilter activeContextFilter = parseActiveContextFilter(pageReqVO.getActiveContextKey());
        if (activeContextFilter.invalid() || activeContextFilter.tenantMismatch()) {
            return PageResult.empty();
        }
        applyActiveContextFilter(pageReqVO, activeContextFilter);
        PageResult<MesProBatchRecordExecutionDO> pageResult = executionMapper.selectPage(pageReqVO);
        return new PageResult<>(buildRespList(pageResult.getList()), pageResult.getTotal());
    }

    @Override
    public MesProBatchRecordExecutionRespVO getBatchRecordExecution(Long id) {
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(id);
        if (execution == null) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS);
        }
        return buildResp(execution);
    }

    @Override
    public void saveBatchRecordExecutionDraft(MesProBatchRecordExecutionSaveDraftReqVO reqVO) {
        MesProBatchRecordExecutionDO execution = getDraftExecution(reqVO.getId());
        MesProBatchRecordExecutionDO update = new MesProBatchRecordExecutionDO()
                .setId(execution.getId())
                .setCellValuesJson(JsonUtils.toJsonString(reqVO.getCellValues()))
                .setRemark(reqVO.getRemark());
        executionMapper.updateById(update);
    }

    @Override
    public MesProBatchRecordExecutionEntryContextRespVO getEntryContext(MesProBatchRecordExecutionEntryContextReqVO reqVO) {
        MesProWorkOrderDO workOrder = requireWorkOrder(reqVO.getWorkOrderId());
        MesProRouteProcessDO routeProcess = requireRouteProcess(reqVO.getRouteProcessId(), reqVO.getRouteId(), reqVO.getProcessId());
        String batchRecordReportId = requireDefaultBatchRecordReportId(routeProcess);
        MesProBatchRecordReportDO report = requireBatchRecordReport(batchRecordReportId);
        MesProRouteDO route = routeProcess.getRouteId() == null ? null : routeMapper.selectById(routeProcess.getRouteId());
        MesProProcessDO process = routeProcess.getProcessId() == null ? null : processMapper.selectById(routeProcess.getProcessId());
        MesMdWorkstationDO workstation = reqVO.getWorkstationId() == null ? null : workstationMapper.selectById(reqVO.getWorkstationId());
        MesProBatchRecordExecutionDO activeExecution = executionMapper.selectActiveByContext(
                workOrder.getId(), reqVO.getTaskId(), routeProcess.getId(), reqVO.getWorkstationId(),
                resolveBatchCode(reqVO.getBatchCode(), workOrder), ACTIVE_EXECUTION_STATUSES);
        String activeContextKey = buildActiveContextKey(workOrder.getId(), reqVO.getTaskId(), routeProcess.getId(),
                reqVO.getWorkstationId(), resolveBatchCode(reqVO.getBatchCode(), workOrder));
        return new MesProBatchRecordExecutionEntryContextRespVO()
                .setWorkOrderId(workOrder.getId())
                .setRouteId(routeProcess.getRouteId())
                .setRouteCode(route == null ? null : route.getCode())
                .setRouteName(route == null ? null : route.getName())
                .setProcessId(routeProcess.getProcessId())
                .setProcessCode(process == null ? null : process.getCode())
                .setProcessName(process == null ? null : process.getName())
                .setRouteProcessId(routeProcess.getId())
                .setTaskId(reqVO.getTaskId())
                .setWorkstationId(reqVO.getWorkstationId())
                .setWorkstationCode(workstation == null ? null : workstation.getCode())
                .setWorkstationName(workstation == null ? null : workstation.getName())
                .setBatchRecordReportId(batchRecordReportId)
                .setBatchRecordReportCode(report.getReportCode())
                .setBatchRecordReportName(report.getReportName())
                .setBatchCode(resolveBatchCode(reqVO.getBatchCode(), workOrder))
                .setCanOpen(Boolean.TRUE)
                .setBindingResolved(Boolean.TRUE)
                .setActiveExecutionId(activeExecution == null ? null : activeExecution.getId())
                .setActiveExecutionStatus(activeExecution == null ? null : activeExecution.getStatus())
                .setActiveContextKey(activeContextKey);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordExecutionOpenOrCreateByContextRespVO openOrCreateByContext(
            MesProBatchRecordExecutionOpenOrCreateByContextReqVO reqVO) {
        MesProWorkOrderDO workOrder = requireWorkOrder(reqVO.getWorkOrderId());
        MesProRouteProcessDO routeProcess = requireRouteProcess(reqVO.getRouteProcessId(), reqVO.getRouteId(), reqVO.getProcessId());
        String batchRecordReportId = requireDefaultBatchRecordReportId(routeProcess);
        MesProBatchRecordReportDO report = requireBatchRecordReport(batchRecordReportId);
        String batchCode = resolveBatchCode(reqVO.getBatchCode(), workOrder);
        MesProBatchRecordExecutionDO existing = executionMapper.selectActiveByContext(
                workOrder.getId(), reqVO.getTaskId(), routeProcess.getId(), reqVO.getWorkstationId(), batchCode,
                ACTIVE_EXECUTION_STATUSES);
        if (existing != null) {
            return buildOpenOrCreateResp(existing, false);
        }
        String executionSnapshotJson = buildExecutionSnapshotFromReport(report);
        MesProBatchRecordExecutionDO execution = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-PENDING-" + System.nanoTime())
                .workOrderId(workOrder.getId())
                .workOrderCode(workOrder.getCode())
                .routeProcessId(routeProcess.getId())
                .taskId(reqVO.getTaskId())
                .workstationId(reqVO.getWorkstationId())
                .batchRecordReportId(batchRecordReportId)
                .batchCode(batchCode)
                .status(EXECUTION_STATUS_DRAFT)
                .sheetLayoutJson(LEGACY_SNAPSHOT_PLACEHOLDER)
                .metaJson(LEGACY_SNAPSHOT_PLACEHOLDER)
                .executionSnapshotJson(executionSnapshotJson)
                .cellValuesJson("[]")
                .remark(null)
                .build();
        executionMapper.insert(execution);
        String executionCode = buildExecutionCode(execution.getId());
        execution.setExecutionCode(executionCode);
        executionMapper.updateById(new MesProBatchRecordExecutionDO()
                .setId(execution.getId())
                .setExecutionCode(executionCode));
        return buildOpenOrCreateResp(execution, true);
    }

    @Override
    public void submitBatchRecordExecution(MesProBatchRecordExecutionSubmitReqVO reqVO) {
        MesProBatchRecordExecutionDO execution = getDraftExecution(reqVO.getId());
        executionSignatureService.recordSubmitSignature(execution.getId(), reqVO.getPassword(), reqVO.getComment());
        executionMapper.updateById(new MesProBatchRecordExecutionDO()
                .setId(execution.getId())
                .setStatus(EXECUTION_STATUS_SUBMITTED));
    }

    private MesProBatchRecordExecutionDO getDraftExecution(Long id) {
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(id);
        if (execution == null) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS);
        }
        if (!Integer.valueOf(EXECUTION_STATUS_DRAFT).equals(execution.getStatus())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID);
        }
        return execution;
    }

    private List<MesProBatchRecordExecutionRespVO> buildRespList(List<MesProBatchRecordExecutionDO> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, MesProRouteProcessDO> routeProcessMap = getRouteProcessMap(list);
        Map<Long, MesProRouteDO> routeMap = getRouteMap(routeProcessMap.values());
        Map<Long, MesProProcessDO> processMap = getProcessMap(routeProcessMap.values());
        Map<Long, MesMdWorkstationDO> workstationMap = getWorkstationMap(list);
        Map<String, MesProBatchRecordReportDO> reportMap = getReportMap(list);
        List<MesProBatchRecordExecutionRespVO> result = new ArrayList<>(list.size());
        for (MesProBatchRecordExecutionDO execution : list) {
            result.add(buildResp(execution,
                    routeMap.get(routeProcessMap.get(execution.getRouteProcessId()) == null
                            ? null : routeProcessMap.get(execution.getRouteProcessId()).getRouteId()),
                    routeProcessMap.get(execution.getRouteProcessId()),
                    processMap.get(routeProcessMap.get(execution.getRouteProcessId()) == null
                            ? null : routeProcessMap.get(execution.getRouteProcessId()).getProcessId()),
                    workstationMap.get(execution.getWorkstationId()),
                    reportMap.get(execution.getBatchRecordReportId()),
                    false));
        }
        return result;
    }

    private MesProBatchRecordExecutionRespVO buildResp(MesProBatchRecordExecutionDO execution) {
        MesProRouteProcessDO routeProcess = execution.getRouteProcessId() == null ? null
                : routeProcessMapper.selectById(execution.getRouteProcessId());
        MesProRouteDO route = routeProcess == null || routeProcess.getRouteId() == null
                ? null : routeMapper.selectById(routeProcess.getRouteId());
        MesProProcessDO process = routeProcess == null || routeProcess.getProcessId() == null
                ? null : processMapper.selectById(routeProcess.getProcessId());
        MesMdWorkstationDO workstation = execution.getWorkstationId() == null ? null
                : workstationMapper.selectById(execution.getWorkstationId());
        MesProBatchRecordReportDO report = StrUtil.isBlank(execution.getBatchRecordReportId()) ? null
                : reportMapper.selectByReportId(execution.getBatchRecordReportId());
        return buildResp(execution, route, routeProcess, process, workstation, report, true);
    }

    private MesProBatchRecordExecutionRespVO buildResp(MesProBatchRecordExecutionDO execution,
                                                       MesProRouteDO route,
                                                       MesProRouteProcessDO routeProcess,
                                                       MesProProcessDO process,
                                                       MesMdWorkstationDO workstation,
                                                       MesProBatchRecordReportDO report,
                                                       boolean includeCellValues) {
        MesProBatchRecordExecutionRespVO respVO = BeanUtils.toBean(execution, MesProBatchRecordExecutionRespVO.class);
        if (route != null) {
            respVO.setRouteCode(route.getCode());
            respVO.setRouteName(route.getName());
        }
        if (routeProcess != null) {
            respVO.setRouteId(routeProcess.getRouteId());
            respVO.setProcessId(routeProcess.getProcessId());
        }
        if (process != null) {
            respVO.setProcessCode(process.getCode());
            respVO.setProcessName(process.getName());
        }
        if (workstation != null) {
            respVO.setWorkstationCode(workstation.getCode());
            respVO.setWorkstationName(workstation.getName());
        }
        if (report != null) {
            respVO.setBatchRecordReportCode(report.getReportCode());
            respVO.setBatchRecordReportName(report.getReportName());
        }
        respVO.setActiveContextKey(buildActiveContextKey(execution.getWorkOrderId(), execution.getTaskId(),
                execution.getRouteProcessId(), execution.getWorkstationId(), execution.getBatchCode()));
        boolean bindingResolved = StrUtil.isNotBlank(execution.getBatchRecordReportId()) && report != null;
        boolean canOpen = bindingResolved && StrUtil.isNotBlank(execution.getExecutionSnapshotJson());
        respVO.setBindingResolved(bindingResolved);
        respVO.setCanOpen(canOpen);
        if (includeCellValues) {
            respVO.setCellValues(JsonUtils.parseArray(execution.getCellValuesJson(), MesProBatchRecordExecutionCellValueVO.class));
        }
        return respVO;
    }

    private MesProBatchRecordExecutionOpenOrCreateByContextRespVO buildOpenOrCreateResp(MesProBatchRecordExecutionDO execution,
                                                                                         boolean created) {
        return new MesProBatchRecordExecutionOpenOrCreateByContextRespVO()
                .setId(execution.getId())
                .setExecutionCode(execution.getExecutionCode())
                .setTemplateId(execution.getTemplateId())
                .setRouteProcessId(execution.getRouteProcessId())
                .setTaskId(execution.getTaskId())
                .setWorkstationId(execution.getWorkstationId())
                .setBatchRecordReportId(execution.getBatchRecordReportId())
                .setBatchCode(execution.getBatchCode())
                .setStatus(execution.getStatus())
                .setActiveContextKey(buildActiveContextKey(execution.getWorkOrderId(), execution.getTaskId(),
                        execution.getRouteProcessId(), execution.getWorkstationId(), execution.getBatchCode()))
                .setCreated(created);
    }

    private MesProWorkOrderDO requireWorkOrder(Long workOrderId) {
        MesProWorkOrderDO workOrder = workOrderMapper.selectById(workOrderId);
        if (workOrder == null) {
            throw exception(PRO_WORK_ORDER_NOT_EXISTS);
        }
        return workOrder;
    }

    private MesProRouteProcessDO requireRouteProcess(Long routeProcessId, Long routeId, Long processId) {
        MesProRouteProcessDO routeProcess = routeProcessId != null
                ? routeProcessMapper.selectById(routeProcessId)
                : routeProcessMapper.selectByRouteIdAndProcessId(routeId, processId);
        if (routeProcess == null) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_ROUTE_PROCESS_NOT_EXISTS);
        }
        return routeProcess;
    }

    private String requireDefaultBatchRecordReportId(MesProRouteProcessDO routeProcess) {
        String batchRecordReportId = StrUtil.trim(routeProcess.getBatchRecordReportId());
        if (StrUtil.isBlank(batchRecordReportId)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_DEFAULT_REPORT_REQUIRED);
        }
        return batchRecordReportId;
    }

    private MesProBatchRecordReportDO requireBatchRecordReport(String batchRecordReportId) {
        MesProBatchRecordReportDO report = reportMapper.selectByReportId(batchRecordReportId);
        if (report == null) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_DEFAULT_REPORT_REQUIRED);
        }
        return report;
    }

    private String resolveBatchCode(String batchCode, MesProWorkOrderDO workOrder) {
        String resolved = StrUtil.trim(batchCode);
        if (StrUtil.isBlank(resolved)) {
            resolved = StrUtil.trim(workOrder.getBatchCode());
        }
        if (StrUtil.isBlank(resolved)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED);
        }
        return resolved;
    }

    private String buildExecutionSnapshot(MesProBatchRecordTemplateDO template) {
        return JsonUtils.toJsonString(new ExecutionSnapshotPayload(
                template.getSheetLayoutJson(), template.getMetaJson()));
    }

    private String buildExecutionSnapshotFromReport(MesProBatchRecordReportDO report) {
        String reportJson = StrUtil.trim(jimuReportGateway.getReportJson(report.getReportId()));
        if (StrUtil.isBlank(reportJson)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SNAPSHOT_SOURCE_UNAVAILABLE);
        }
        JSONObject root = JSON.parseObject(reportJson);
        JSONObject snapshot = new JSONObject(true);
        snapshot.put("snapshotVersion", SNAPSHOT_VERSION);
        snapshot.put("source", buildSnapshotSource(report));
        snapshot.put("layout", buildSnapshotLayout(root));
        snapshot.put("meta", buildSnapshotMeta(root, report));
        snapshot.put("fields", extractSnapshotFields(root));
        return snapshot.toJSONString();
    }

    private Map<Long, MesProRouteProcessDO> getRouteProcessMap(List<MesProBatchRecordExecutionDO> executions) {
        Set<Long> routeProcessIds = new LinkedHashSet<>();
        executions.stream().map(MesProBatchRecordExecutionDO::getRouteProcessId)
                .filter(id -> id != null).forEach(routeProcessIds::add);
        if (routeProcessIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap(
                routeProcessMapper.selectBatchIds(routeProcessIds), MesProRouteProcessDO::getId);
    }

    private Map<Long, MesProRouteDO> getRouteMap(Collection<MesProRouteProcessDO> routeProcesses) {
        Set<Long> routeIds = new LinkedHashSet<>();
        routeProcesses.stream().filter(item -> item != null && item.getRouteId() != null)
                .forEach(item -> routeIds.add(item.getRouteId()));
        if (routeIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap(
                routeMapper.selectBatchIds(routeIds), MesProRouteDO::getId);
    }

    private Map<Long, MesProProcessDO> getProcessMap(Collection<MesProRouteProcessDO> routeProcesses) {
        Set<Long> processIds = new LinkedHashSet<>();
        routeProcesses.stream().filter(item -> item != null && item.getProcessId() != null)
                .forEach(item -> processIds.add(item.getProcessId()));
        return processIds.isEmpty() ? Collections.emptyMap() : cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap(
                processMapper.selectBatchIds(processIds), MesProProcessDO::getId);
    }

    private Map<Long, MesMdWorkstationDO> getWorkstationMap(List<MesProBatchRecordExecutionDO> executions) {
        Set<Long> workstationIds = new LinkedHashSet<>();
        executions.stream().map(MesProBatchRecordExecutionDO::getWorkstationId)
                .filter(id -> id != null).forEach(workstationIds::add);
        return workstationIds.isEmpty() ? Collections.emptyMap() : cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap(
                workstationMapper.selectBatchIds(workstationIds), MesMdWorkstationDO::getId);
    }

    private Map<String, MesProBatchRecordReportDO> getReportMap(List<MesProBatchRecordExecutionDO> executions) {
        Set<String> reportIds = new LinkedHashSet<>();
        executions.stream().map(MesProBatchRecordExecutionDO::getBatchRecordReportId)
                .filter(StrUtil::isNotBlank).forEach(reportIds::add);
        if (reportIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap(
                reportMapper.selectListByReportIds(reportIds), MesProBatchRecordReportDO::getReportId);
    }

    private String buildActiveContextKey(Long workOrderId, Long taskId, Long routeProcessId,
                                         Long workstationId, String batchCode) {
        Long tenantId = TenantContextHolder.getTenantId();
        return String.format(Locale.ROOT, "%s:%s:%s:%s:%s:%s",
                tenantId == null ? "0" : String.valueOf(tenantId),
                workOrderId == null ? "" : String.valueOf(workOrderId),
                taskId == null ? "" : String.valueOf(taskId),
                routeProcessId == null ? "" : String.valueOf(routeProcessId),
                workstationId == null ? "" : String.valueOf(workstationId),
                StrUtil.nullToEmpty(batchCode));
    }

    private void applyActiveContextFilter(MesProBatchRecordExecutionPageReqVO pageReqVO, ActiveContextFilter filter) {
        if (!filter.present()) {
            return;
        }
        pageReqVO.setWorkOrderId(filter.workOrderId());
        pageReqVO.setTaskId(filter.taskId());
        pageReqVO.setRouteProcessId(filter.routeProcessId());
        pageReqVO.setWorkstationId(filter.workstationId());
        pageReqVO.setBatchCode(filter.batchCode());
    }

    private ActiveContextFilter parseActiveContextFilter(String activeContextKey) {
        if (StrUtil.isBlank(activeContextKey)) {
            return ActiveContextFilter.absentFilter();
        }
        String[] parts = StrUtil.splitToArray(activeContextKey, ':');
        if (parts.length != 6) {
            return ActiveContextFilter.invalidFilter();
        }
        Long tenantId = parseNullableLong(parts[0]);
        Long currentTenantId = TenantContextHolder.getTenantId();
        boolean tenantMismatch = tenantId != null && currentTenantId != null && !tenantId.equals(currentTenantId);
        return new ActiveContextFilter(true, false, tenantMismatch,
                parseNullableLong(parts[1]),
                parseNullableLong(parts[2]),
                parseNullableLong(parts[3]),
                parseNullableLong(parts[4]),
                StrUtil.emptyToNull(parts[5]));
    }

    private Long parseNullableLong(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        return Long.valueOf(value);
    }

    private JSONObject buildSnapshotSource(MesProBatchRecordReportDO report) {
        JSONObject source = new JSONObject(true);
        source.put("type", "JMREPORT");
        source.put("reportId", report.getReportId());
        source.put("reportCode", report.getReportCode());
        source.put("reportName", report.getReportName());
        return source;
    }

    private JSONObject buildSnapshotLayout(JSONObject root) {
        JSONObject layout = new JSONObject(true);
        layout.put("rows", root.getJSONObject("rows"));
        layout.put("cols", root.getJSONObject("cols"));
        layout.put("merges", root.getJSONArray("merges"));
        return layout;
    }

    private JSONObject buildSnapshotMeta(JSONObject root, MesProBatchRecordReportDO report) {
        JSONObject meta = new JSONObject(true);
        meta.put("name", root.getString("name"));
        meta.put("tableTitle", report.getTableTitle());
        meta.put("sourceTableIndex", report.getSourceTableIndex());
        meta.put("fillFormInfo", root.getJSONObject("fillFormInfo"));
        meta.put("printConfig", root.getJSONObject("printConfig"));
        meta.put("dataRectWidth", root.get("dataRectWidth"));
        return meta;
    }

    private JSONArray extractSnapshotFields(JSONObject root) {
        JSONArray fields = new JSONArray();
        JSONObject rows = root.getJSONObject("rows");
        if (rows == null || rows.isEmpty()) {
            return fields;
        }
        List<Integer> rowIndexes = rows.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .toList();
        for (Integer rowIndex : rowIndexes) {
            JSONObject row = rows.getJSONObject(String.valueOf(rowIndex));
            if (row == null) {
                continue;
            }
            JSONObject cells = row.getJSONObject("cells");
            if (cells == null || cells.isEmpty()) {
                continue;
            }
            List<Integer> columnIndexes = cells.keySet().stream()
                    .filter(StrUtil::isNumeric)
                    .map(Integer::valueOf)
                    .sorted()
                    .toList();
            for (Integer columnIndex : columnIndexes) {
                JSONObject cell = cells.getJSONObject(String.valueOf(columnIndex));
                if (cell == null) {
                    continue;
                }
                JSONObject fillForm = cell.getJSONObject("fillForm");
                if (fillForm == null || StrUtil.isBlank(fillForm.getString("field"))) {
                    continue;
                }
                JSONObject field = new JSONObject(true);
                field.put("fieldKey", fillForm.getString("field"));
                field.put("label", resolveFieldLabel(rows, rowIndex, columnIndex, cell, fillForm));
                field.put("rowIndex", rowIndex);
                field.put("columnIndex", columnIndex);
                field.put("component", StrUtil.blankToDefault(fillForm.getString("componentFlag"),
                        StrUtil.blankToDefault(fillForm.getString("component"), "input-text")));
                field.put("required", fillForm.getBooleanValue("required"));
                fields.add(field);
            }
        }
        return fields;
    }

    private String resolveFieldLabel(JSONObject rows, Integer rowIndex, Integer columnIndex,
                                     JSONObject cell, JSONObject fillForm) {
        String direct = firstNonBlank(
                fillForm.getString("label"),
                fillForm.getString("labelText"),
                cell.getString("text"));
        if (StrUtil.isNotBlank(direct)) {
            return direct.trim();
        }
        JSONObject row = rows.getJSONObject(String.valueOf(rowIndex));
        if (row == null) {
            return fillForm.getString("field");
        }
        JSONObject cells = row.getJSONObject("cells");
        if (cells == null) {
            return fillForm.getString("field");
        }
        for (int cursor = columnIndex - 1; cursor >= 0; cursor--) {
            JSONObject leftCell = cells.getJSONObject(String.valueOf(cursor));
            if (leftCell == null) {
                continue;
            }
            String text = StrUtil.trim(leftCell.getString("text"));
            if (StrUtil.isNotBlank(text)) {
                return text;
            }
        }
        return fillForm.getString("field");
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private String buildExecutionCode(Long id) {
        return "BRE" + LocalDateTime.now().format(EXECUTION_CODE_TIME_FORMATTER)
                + String.format(Locale.ROOT, "%04d", id % 10000);
    }

    private record ExecutionSnapshotPayload(String sheetLayoutJson, String metaJson) {
    }

    private record ActiveContextFilter(boolean present, boolean invalid, boolean tenantMismatch,
                                       Long workOrderId, Long taskId, Long routeProcessId,
                                       Long workstationId, String batchCode) {

        private static ActiveContextFilter absentFilter() {
            return new ActiveContextFilter(false, false, false, null, null, null, null, null);
        }

        private static ActiveContextFilter invalidFilter() {
            return new ActiveContextFilter(true, true, false, null, null, null, null, null);
        }
    }
}
