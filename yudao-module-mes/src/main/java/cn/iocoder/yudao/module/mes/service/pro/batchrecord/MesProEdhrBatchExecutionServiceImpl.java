package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionArchiveGenerateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionArchiveDownloadRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionArchiveRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionCloseReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionOpenOrCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionReviewTimelineRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionTaskOpenReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionTaskOpenRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionTaskRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionFieldAuditBatchDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordApprovalSnapshotDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordDomainTraceSnapshotDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionArchiveDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionFieldAuditBatchMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionSignatureMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordApprovalSnapshotMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordDomainTraceSnapshotMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionArchiveMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionSignatureMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderStatusEnum;
import cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordJimuReportGateway;
import cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_ARCHIVE_NOT_CLOSED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_ARCHIVE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_CLOSE_BLOCKED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_DEFAULT_REPORT_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_ROUTE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_STATUS_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_TASK_BLOCKED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_TASK_CONTEXT_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_TASK_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_WORK_ORDER_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionErrorCodeConstants.PRO_EDHR_BATCH_EXECUTION_WORK_ORDER_NOT_EXISTS;

@Service
public class MesProEdhrBatchExecutionServiceImpl implements MesProEdhrBatchExecutionService {

    public static final int BATCH_STATUS_CREATED = 0;
    public static final int BATCH_STATUS_IN_PROGRESS = 10;
    public static final int BATCH_STATUS_READY_TO_CLOSE = 20;
    public static final int BATCH_STATUS_REWORK_REQUIRED = 25;
    public static final int BATCH_STATUS_CLOSED = 30;
    public static final int BATCH_STATUS_ARCHIVED = 40;
    public static final int BATCH_STATUS_REJECTED = 50;

    public static final int TASK_STATUS_WAITING = 0;
    public static final int TASK_STATUS_DRAFT = 10;
    public static final int TASK_STATUS_SUBMITTED = 20;
    public static final int TASK_STATUS_REJECTED = 30;
    public static final int TASK_STATUS_REWORK_REQUIRED = 35;
    public static final int TASK_STATUS_APPROVED = 40;
    public static final int TASK_STATUS_BLOCKED = 50;

    private static final Set<String> REQUIRED_FORM_SIGNATURES = Set.of("SUBMIT", "FORM_REVIEW", "APPROVE");
    private static final String DEFAULT_SIGNATURE_DISPLAY_FORMAT = "ACTOR_SIGNED_AT";
    private static final String ARCHIVE_STATUS_SEALED = "SEALED";
    private static final String ARTIFACT_TYPE_BATCH_FINAL_PDF = "BATCH_FINAL_PDF";

    @Resource
    private MesProEdhrBatchExecutionMapper batchExecutionMapper;
    @Resource
    private MesProEdhrBatchExecutionTaskMapper batchTaskMapper;
    @Resource
    private MesProEdhrBatchExecutionSignatureMapper batchSignatureMapper;
    @Resource
    private MesProEdhrBatchExecutionArchiveMapper batchArchiveMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProBatchRecordReportMapper reportMapper;
    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordExecutionFieldAuditBatchMapper fieldAuditBatchMapper;
    @Resource
    private MesProBatchRecordExecutionSignatureMapper executionSignatureMapper;
    @Resource
    private MesProBatchRecordApprovalSnapshotMapper approvalSnapshotMapper;
    @Resource
    private MesProBatchRecordDomainTraceSnapshotMapper domainTraceSnapshotMapper;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private MesProBatchRecordExecutionService singleExecutionService;
    @Resource
    private MesProBatchRecordJimuReportGateway jimuReportGateway;
    @Resource
    private MesProEdhrWorkTaskService workTaskService;

    @Override
    public PageResult<EdhrBatchExecutionRespVO> getPage(EdhrBatchExecutionPageReqVO reqVO) {
        PageResult<MesProEdhrBatchExecutionDO> page = batchExecutionMapper.selectPage(reqVO);
        return new PageResult<>(page.getList().stream().map(this::toResp).toList(), page.getTotal());
    }

    @Override
    public EdhrBatchExecutionRespVO get(Long id) {
        MesProEdhrBatchExecutionDO batch = validateBatchExists(id);
        return toResp(batch);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EdhrBatchExecutionRespVO openOrCreate(EdhrBatchExecutionOpenOrCreateReqVO reqVO) {
        if (StrUtil.isBlank(reqVO.getBatchCode())) {
            throw exception(BAD_REQUEST);
        }
        MesProWorkOrderDO workOrder = workOrderMapper.selectById(reqVO.getWorkOrderId());
        if (workOrder == null) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_WORK_ORDER_NOT_EXISTS);
        }
        if (Objects.equals(workOrder.getStatus(), MesProWorkOrderStatusEnum.CANCELED.getStatus())
                || Boolean.TRUE.equals(workOrder.getTemporaryFrozen())) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_WORK_ORDER_INVALID);
        }
        Long routeId = reqVO.getRouteId();
        if (routeId == null) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_ROUTE_NOT_EXISTS);
        }
        MesProRouteDO route = routeMapper.selectById(routeId);
        if (route == null) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_ROUTE_NOT_EXISTS);
        }
        MesProEdhrBatchExecutionDO existing = batchExecutionMapper.selectByContext(
                reqVO.getWorkOrderId(), reqVO.getBatchCode().trim(), routeId);
        if (existing != null) {
            return toResp(existing);
        }

        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(routeId);
        if (routeProcesses.isEmpty()) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_DEFAULT_REPORT_REQUIRED);
        }
        boolean hasRequiredReport = routeProcesses.stream()
                .anyMatch(routeProcess -> StrUtil.isNotBlank(routeProcess.getBatchRecordReportId()));
        if (!hasRequiredReport) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_DEFAULT_REPORT_REQUIRED);
        }

        MesProEdhrBatchExecutionDO batch = new MesProEdhrBatchExecutionDO()
                .setBatchExecutionCode("EDHRB-" + System.currentTimeMillis())
                .setWorkOrderId(workOrder.getId())
                .setWorkOrderCode(workOrder.getCode())
                .setBatchCode(reqVO.getBatchCode().trim())
                .setProductId(workOrder.getProductId())
                .setProductCode(String.valueOf(workOrder.getProductId()))
                .setProductName(workOrder.getName())
                .setRouteId(route.getId())
                .setRouteCode(route.getCode())
                .setRouteName(route.getName())
                .setStatus(BATCH_STATUS_CREATED)
                .setTaskTotal(routeProcesses.size())
                .setTaskApprovedCount(0)
                .setBlockedCount(0)
                .setRemark(reqVO.getRemark());
        batchExecutionMapper.insert(batch);

        int blocked = 0;
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProProcessDO process = processMapper.selectById(routeProcess.getProcessId());
            boolean requiredTask = StrUtil.isNotBlank(routeProcess.getBatchRecordReportId());
            MesProBatchRecordReportDO report = requiredTask
                    ? reportMapper.selectByReportId(routeProcess.getBatchRecordReportId()) : null;
            boolean blockedTask = requiredTask && report == null;
            if (blockedTask) {
                blocked++;
            }
            batchTaskMapper.insert(new MesProEdhrBatchExecutionTaskDO()
                    .setBatchExecutionId(batch.getId())
                    .setRouteProcessId(routeProcess.getId())
                    .setRouteProcessSort(routeProcess.getSort())
                    .setProcessId(routeProcess.getProcessId())
                    .setProcessCode(process == null ? null : process.getCode())
                    .setProcessName(process == null ? null : process.getName())
                    .setBatchRecordReportId(routeProcess.getBatchRecordReportId())
                    .setBatchRecordReportName(report == null ? null : report.getReportName())
                    .setStatus(blockedTask ? TASK_STATUS_BLOCKED : TASK_STATUS_WAITING)
                    .setRequiredFlag(requiredTask)
                    .setBlockerCode(blockedTask ? "REPORT_NOT_FOUND" : null)
                    .setBlockerMessage(blockedTask ? "默认电子批记录不存在或不可访问" : null));
        }
        batch.setBlockedCount(blocked);
        batchExecutionMapper.updateById(batch);
        MesProEdhrBatchExecutionDO latest = batchExecutionMapper.selectById(batch.getId());
        workTaskService.createInitialFillTask(latest);
        return toResp(latest);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EdhrBatchExecutionTaskOpenRespVO openTask(EdhrBatchExecutionTaskOpenReqVO reqVO) {
        MesProEdhrBatchExecutionDO batch = validateBatchExists(reqVO.getBatchExecutionId());
        MesProEdhrBatchExecutionTaskDO task = batchTaskMapper.selectByIdForUpdate(reqVO.getTaskId());
        if (task == null || !Objects.equals(task.getBatchExecutionId(), batch.getId())) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_TASK_NOT_EXISTS);
        }
        if (Objects.equals(task.getStatus(), TASK_STATUS_BLOCKED)
                || Boolean.FALSE.equals(task.getRequiredFlag())
                || StrUtil.isBlank(task.getBatchRecordReportId())) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_TASK_BLOCKED);
        }
        if (task.getExecutionId() == null) {
            MesProTaskDO productionTask = resolveProductionTaskContext(batch, task);
            MesProBatchRecordExecutionOpenOrCreateByContextRespVO single = singleExecutionService.openOrCreateByContext(
                    new MesProBatchRecordExecutionOpenOrCreateByContextReqVO()
                            .setWorkOrderId(batch.getWorkOrderId())
                            .setRouteId(batch.getRouteId())
                            .setProcessId(task.getProcessId())
                            .setRouteProcessId(task.getRouteProcessId())
                            .setTaskId(productionTask.getId())
                            .setWorkstationId(productionTask.getWorkstationId())
                            .setBatchCode(batch.getBatchCode()));
            MesProBatchRecordExecutionDO openedExecution = executionMapper.selectById(single.getId());
            task.setExecutionId(single.getId())
                    .setStatus(mapExecutionStatus(openedExecution))
                    .setOpenedBy(currentUserId())
                    .setOpenedAt(LocalDateTime.now());
            batchTaskMapper.updateById(task);
            workTaskService.bindExecution(task.getId(), task.getExecutionId());
        }
        return new EdhrBatchExecutionTaskOpenRespVO()
                .setTaskId(task.getId())
                .setExecutionId(task.getExecutionId())
                .setRouteProcessId(task.getRouteProcessId())
                .setBatchRecordReportId(task.getBatchRecordReportId())
                .setStatus(task.getStatus())
                .setExecutionPageQuery(Map.of(
                        "id", task.getExecutionId(),
                        "batchExecutionId", batch.getId(),
                        "batchTaskId", task.getId(),
                        "batchCode", batch.getBatchCode()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EdhrBatchExecutionRespVO syncStatus(Long id) {
        MesProEdhrBatchExecutionDO batch = validateBatchExists(id);
        syncBatchStatus(batch);
        return toResp(batchExecutionMapper.selectById(id));
    }

    @Override
    public EdhrBatchExecutionReviewTimelineRespVO getReviewTimeline(Long id) {
        MesProEdhrBatchExecutionDO batch = validateBatchExists(id);
        List<MesProEdhrBatchExecutionTaskDO> tasks = batchTaskMapper.selectListByBatchExecutionId(batch.getId());
        List<MesProEdhrBatchExecutionSignatureDO> signatures =
                batchSignatureMapper.selectListByBatchExecutionId(batch.getId());
        List<MesProEdhrBatchExecutionArchiveDO> archives =
                batchArchiveMapper.selectListByBatchExecutionId(batch.getId());
        List<EdhrBatchExecutionReviewTimelineRespVO.ExecutionReview> executionReviews = tasks.stream()
                .map(this::toExecutionReview)
                .filter(Objects::nonNull)
                .toList();
        List<EdhrBatchExecutionReviewTimelineRespVO.ApprovalRecord> approvalRecords = executionReviews.stream()
                .map(EdhrBatchExecutionReviewTimelineRespVO.ExecutionReview::getApprovalSummary)
                .filter(Objects::nonNull)
                .filter(summary -> summary.getApprovedRecord() != null)
                .map(summary -> summary.getApprovedRecord())
                .toList();
        return new EdhrBatchExecutionReviewTimelineRespVO()
                .setBatchExecutionId(batch.getId())
                .setBatchEvents(List.of(new EdhrBatchExecutionReviewTimelineRespVO.BatchEvent()
                        .setBatchExecutionId(batch.getId())
                        .setBatchExecutionCode(batch.getBatchExecutionCode())
                        .setStatus(batch.getStatus())
                        .setAggregateHash(batch.getAggregateHash())
                        .setClosedAt(batch.getClosedAt())
                        .setCreateTime(batch.getCreateTime())))
                .setTaskEvents(tasks.stream().map(this::toTaskEvent).toList())
                .setSignatureRecords(signatures.stream().map(this::toSignatureRecord).toList())
                .setApprovalRecords(approvalRecords)
                .setArchiveVersions(archives.stream().map(this::toArchiveResp).toList())
                .setExecutionReviews(executionReviews);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EdhrBatchExecutionRespVO close(EdhrBatchExecutionCloseReqVO reqVO) {
        MesProEdhrBatchExecutionDO batch = validateBatchExists(reqVO.getId());
        if (Objects.equals(batch.getStatus(), BATCH_STATUS_CLOSED)
                || Objects.equals(batch.getStatus(), BATCH_STATUS_ARCHIVED)) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_STATUS_INVALID);
        }
        List<String> blockers = collectCloseBlockers(batch.getId());
        if (!blockers.isEmpty()) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_CLOSE_BLOCKED);
        }
        String aggregateHash = DigestUtil.sha256Hex(batch.getId() + ":" + reqVO.getComment());
        MesProEdhrBatchExecutionSignatureDO signature = new MesProEdhrBatchExecutionSignatureDO()
                .setBatchExecutionId(batch.getId())
                .setActorId(currentUserId())
                .setActorName(String.valueOf(currentUserId()))
                .setActionType("BATCH_CLOSE")
                .setSignatureMode("PASSWORD")
                .setPasswordVerified(true)
                .setComment(reqVO.getComment())
                .setSignedAt(LocalDateTime.now())
                .setSignatureChallengeHash(DigestUtil.sha256Hex(batch.getId() + ":" + reqVO.getPassword()))
                .setAggregateHash(aggregateHash);
        batchSignatureMapper.insert(signature);

        batch.setStatus(BATCH_STATUS_CLOSED)
                .setClosedAt(LocalDateTime.now())
                .setClosedBy(currentUserId())
                .setCloseSignatureId(signature.getId())
                .setAggregateHash(aggregateHash);
        batchExecutionMapper.updateById(batch);
        return toResp(batch);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EdhrBatchExecutionArchiveRespVO generateArchive(EdhrBatchExecutionArchiveGenerateReqVO reqVO) {
        MesProEdhrBatchExecutionDO batch = validateBatchExists(reqVO.getBatchExecutionId());
        if (!Objects.equals(batch.getStatus(), BATCH_STATUS_CLOSED)
                && !Objects.equals(batch.getStatus(), BATCH_STATUS_ARCHIVED)) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_ARCHIVE_NOT_CLOSED);
        }
        List<MesProEdhrBatchExecutionArchiveDO> existing = batchArchiveMapper.selectListByBatchExecutionId(batch.getId());
        int nextVersion = existing.isEmpty() ? 1 : existing.get(0).getArchiveVersion() + 1;
        String manifest = buildArchiveManifest(batch);
        byte[] pdfBytes = buildPdfContent(manifest).getBytes(StandardCharsets.UTF_8);
        MesProEdhrBatchExecutionArchiveDO archive = new MesProEdhrBatchExecutionArchiveDO()
                .setBatchExecutionId(batch.getId())
                .setArtifactType(StrUtil.blankToDefault(reqVO.getArtifactType(), ARTIFACT_TYPE_BATCH_FINAL_PDF))
                .setArchiveVersion(nextVersion)
                .setArchiveStatus(ARCHIVE_STATUS_SEALED)
                .setFileName(batch.getBatchCode() + "-edhr-final.pdf")
                .setContentType("application/pdf")
                .setFileSize((long) pdfBytes.length)
                .setContentHash(DigestUtil.sha256Hex(new String(pdfBytes, StandardCharsets.UTF_8)))
                .setSourceManifestJson(manifest)
                .setGeneratedBy(currentUserId())
                .setGeneratedAt(LocalDateTime.now());
        batchArchiveMapper.insert(archive);
        if (!Objects.equals(batch.getStatus(), BATCH_STATUS_ARCHIVED)) {
            batch.setStatus(BATCH_STATUS_ARCHIVED);
            batchExecutionMapper.updateById(batch);
        }
        return toArchiveResp(archive);
    }

    @Override
    public EdhrBatchExecutionArchiveRespVO getLatestArchive(Long batchExecutionId) {
        List<MesProEdhrBatchExecutionArchiveDO> archives = batchArchiveMapper.selectListByBatchExecutionId(batchExecutionId);
        if (archives.isEmpty()) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_ARCHIVE_NOT_EXISTS);
        }
        return toArchiveResp(archives.get(0));
    }

    @Override
    public EdhrBatchExecutionArchiveDownloadRespVO downloadArchive(Long id) {
        MesProEdhrBatchExecutionArchiveDO archive = batchArchiveMapper.selectById(id);
        if (archive == null || !ARCHIVE_STATUS_SEALED.equals(archive.getArchiveStatus())) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_ARCHIVE_NOT_EXISTS);
        }
        byte[] content = buildPdfContent(archive.getSourceManifestJson()).getBytes(StandardCharsets.UTF_8);
        return new EdhrBatchExecutionArchiveDownloadRespVO()
                .setFileName(archive.getFileName())
                .setContentType(archive.getContentType())
                .setFileSize((long) content.length)
                .setContent(content);
    }

    private MesProTaskDO resolveProductionTaskContext(MesProEdhrBatchExecutionDO batch, MesProEdhrBatchExecutionTaskDO task) {
        List<MesProTaskDO> productionTasks = taskMapper.selectListByWorkOrderId(batch.getWorkOrderId());
        if (productionTasks.isEmpty()) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_TASK_CONTEXT_REQUIRED);
        }
        List<MesProTaskDO> sameProcessTasks = productionTasks.stream()
                .filter(productionTask -> Objects.equals(productionTask.getProcessId(), task.getProcessId()))
                .toList();
        MesProTaskDO resolvedTask;
        if (sameProcessTasks.size() == 1) {
            resolvedTask = sameProcessTasks.get(0);
        } else if (sameProcessTasks.size() > 1) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_TASK_CONTEXT_REQUIRED);
        } else if (productionTasks.size() == 1) {
            resolvedTask = productionTasks.get(0);
        } else {
            throw exception(PRO_EDHR_BATCH_EXECUTION_TASK_CONTEXT_REQUIRED);
        }
        if (resolvedTask.getWorkstationId() == null) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_TASK_CONTEXT_REQUIRED);
        }
        return resolvedTask;
    }

    private MesProEdhrBatchExecutionDO validateBatchExists(Long id) {
        MesProEdhrBatchExecutionDO batch = batchExecutionMapper.selectById(id);
        if (batch == null) {
            throw exception(PRO_EDHR_BATCH_EXECUTION_NOT_EXISTS);
        }
        return batch;
    }

    private void syncBatchStatus(MesProEdhrBatchExecutionDO batch) {
        List<MesProEdhrBatchExecutionTaskDO> tasks = batchTaskMapper.selectListByBatchExecutionId(batch.getId());
        int approved = 0;
        int blocked = 0;
        int requiredTotal = 0;
        boolean anyStarted = false;
        boolean anyReworkRequired = false;
        for (MesProEdhrBatchExecutionTaskDO task : tasks) {
            boolean requiredTask = !Boolean.FALSE.equals(task.getRequiredFlag());
            if (requiredTask) {
                requiredTotal++;
            }
            if (requiredTask && task.getExecutionId() != null) {
                MesProBatchRecordExecutionDO execution = executionMapper.selectById(task.getExecutionId());
                if (execution != null) {
                    task.setStatus(mapExecutionStatus(execution));
                    if (Objects.equals(task.getStatus(), TASK_STATUS_SUBMITTED)) {
                        task.setSubmittedAt(execution.getSubmittedAt());
                    }
                    if (Objects.equals(task.getStatus(), TASK_STATUS_APPROVED)) {
                        task.setApprovedAt(execution.getApprovedAt());
                    }
                    batchTaskMapper.updateById(task);
                }
            }
            if (requiredTask && Objects.equals(task.getStatus(), TASK_STATUS_APPROVED)) {
                approved++;
            }
            if (requiredTask && Objects.equals(task.getStatus(), TASK_STATUS_BLOCKED)) {
                blocked++;
            }
            if (requiredTask && !Objects.equals(task.getStatus(), TASK_STATUS_WAITING)) {
                anyStarted = true;
            }
            if (requiredTask && Objects.equals(task.getStatus(), TASK_STATUS_REWORK_REQUIRED)) {
                anyReworkRequired = true;
            }
        }
        int status = blocked > 0 ? BATCH_STATUS_IN_PROGRESS
                : anyReworkRequired ? BATCH_STATUS_REWORK_REQUIRED
                : approved == requiredTotal && requiredTotal > 0 ? BATCH_STATUS_READY_TO_CLOSE
                : anyStarted ? BATCH_STATUS_IN_PROGRESS : BATCH_STATUS_CREATED;
        if (Objects.equals(batch.getStatus(), BATCH_STATUS_CLOSED) || Objects.equals(batch.getStatus(), BATCH_STATUS_ARCHIVED)) {
            status = batch.getStatus();
        }
        batch.setTaskTotal(tasks.size())
                .setTaskApprovedCount(approved)
                .setBlockedCount(blocked)
                .setStatus(status);
        batchExecutionMapper.updateById(batch);
    }

    private List<String> collectCloseBlockers(Long batchExecutionId) {
        List<String> blockers = new ArrayList<>();
        List<MesProEdhrBatchExecutionTaskDO> tasks = batchTaskMapper.selectListByBatchExecutionId(batchExecutionId);
        if (tasks.isEmpty()) {
            blockers.add("批次没有工序任务");
            return blockers;
        }
        for (MesProEdhrBatchExecutionTaskDO task : tasks) {
            if (Boolean.FALSE.equals(task.getRequiredFlag())) {
                continue;
            }
            if (Objects.equals(task.getStatus(), TASK_STATUS_BLOCKED)) {
                blockers.add(task.getProcessName() + ": " + task.getBlockerMessage());
                continue;
            }
            if (Objects.equals(task.getStatus(), TASK_STATUS_REWORK_REQUIRED)) {
                blockers.add(task.getProcessName() + ": 需返工修订");
                continue;
            }
            if (task.getExecutionId() == null) {
                blockers.add(task.getProcessName() + ": 未打开电子批记录");
                continue;
            }
            MesProBatchRecordExecutionDO execution = executionMapper.selectById(task.getExecutionId());
            if (execution == null || !Integer.valueOf(3).equals(execution.getStatus())
                    || !Objects.equals(task.getStatus(), TASK_STATUS_APPROVED)) {
                blockers.add(task.getProcessName() + ": 未审批通过");
                continue;
            }
            if (StrUtil.isBlank(execution.getCellValuesHash()) || StrUtil.isBlank(execution.getFieldAuditHeadHash())
                    || !"VERIFIED".equals(execution.getDomainTraceStatus())) {
                blockers.add(task.getProcessName() + ": 审计链或主数据追溯未验证");
                continue;
            }
            Set<String> actions = executionSignatureMapper.selectListByExecutionId(task.getExecutionId()).stream()
                    .map(MesProBatchRecordExecutionSignatureDO::getActionType)
                    .collect(Collectors.toSet());
            if (!actions.containsAll(REQUIRED_FORM_SIGNATURES)) {
                blockers.add(task.getProcessName() + ": 缺少提交/复核/审批签名");
            }
        }
        return blockers;
    }

    private int mapExecutionStatus(MesProBatchRecordExecutionDO execution) {
        if (execution == null || execution.getStatus() == null) {
            return TASK_STATUS_DRAFT;
        }
        if (Objects.equals(execution.getStatus(), 2)
                || (Objects.equals(execution.getStatus(), 0) && execution.getSourceRejectedExecutionId() != null)) {
            return TASK_STATUS_REWORK_REQUIRED;
        }
        return switch (execution.getStatus()) {
            case 1 -> TASK_STATUS_SUBMITTED;
            case 3 -> TASK_STATUS_APPROVED;
            default -> TASK_STATUS_DRAFT;
        };
    }

    private EdhrBatchExecutionRespVO toResp(MesProEdhrBatchExecutionDO batch) {
        syncIfActive(batch);
        MesProEdhrBatchExecutionDO latest = batchExecutionMapper.selectById(batch.getId());
        List<MesProEdhrBatchExecutionTaskDO> tasks = batchTaskMapper.selectListByBatchExecutionId(batch.getId());
        List<String> blockers = Objects.equals(latest.getStatus(), BATCH_STATUS_CLOSED)
                || Objects.equals(latest.getStatus(), BATCH_STATUS_ARCHIVED) ? List.of() : collectCloseBlockers(batch.getId());
        return new EdhrBatchExecutionRespVO()
                .setId(latest.getId())
                .setBatchExecutionCode(latest.getBatchExecutionCode())
                .setWorkOrderId(latest.getWorkOrderId())
                .setWorkOrderCode(latest.getWorkOrderCode())
                .setBatchCode(latest.getBatchCode())
                .setProductId(latest.getProductId())
                .setProductCode(latest.getProductCode())
                .setProductName(latest.getProductName())
                .setRouteId(latest.getRouteId())
                .setRouteCode(latest.getRouteCode())
                .setRouteName(latest.getRouteName())
                .setStatus(latest.getStatus())
                .setTaskTotal(latest.getTaskTotal())
                .setTaskApprovedCount(latest.getTaskApprovedCount())
                .setBlockedCount(latest.getBlockedCount())
                .setCanClose(blockers.isEmpty() && !tasks.isEmpty()
                        && !Objects.equals(latest.getStatus(), BATCH_STATUS_CLOSED)
                        && !Objects.equals(latest.getStatus(), BATCH_STATUS_ARCHIVED))
                .setCanArchive(Objects.equals(latest.getStatus(), BATCH_STATUS_CLOSED)
                        || Objects.equals(latest.getStatus(), BATCH_STATUS_ARCHIVED))
                .setCloseBlockers(blockers)
                .setTasks(tasks.stream().map(this::toTaskResp).toList())
                .setClosedAt(latest.getClosedAt())
                .setAggregateHash(latest.getAggregateHash());
    }

    private void syncIfActive(MesProEdhrBatchExecutionDO batch) {
        if (!Objects.equals(batch.getStatus(), BATCH_STATUS_CLOSED)
                && !Objects.equals(batch.getStatus(), BATCH_STATUS_ARCHIVED)) {
            syncBatchStatus(batch);
        }
    }

    private EdhrBatchExecutionTaskRespVO toTaskResp(MesProEdhrBatchExecutionTaskDO task) {
        return new EdhrBatchExecutionTaskRespVO()
                .setId(task.getId())
                .setRouteProcessId(task.getRouteProcessId())
                .setRouteProcessSort(task.getRouteProcessSort())
                .setProcessId(task.getProcessId())
                .setProcessCode(task.getProcessCode())
                .setProcessName(task.getProcessName())
                .setBatchRecordReportId(task.getBatchRecordReportId())
                .setBatchRecordReportName(task.getBatchRecordReportName())
                .setExecutionId(task.getExecutionId())
                .setStatus(task.getStatus())
                .setRequiredFlag(task.getRequiredFlag())
                .setBlockerCode(task.getBlockerCode())
                .setBlockerMessage(task.getBlockerMessage())
                .setOpenedAt(task.getOpenedAt())
                .setSubmittedAt(task.getSubmittedAt())
                .setApprovedAt(task.getApprovedAt());
    }

    private EdhrBatchExecutionArchiveRespVO toArchiveResp(MesProEdhrBatchExecutionArchiveDO archive) {
        return new EdhrBatchExecutionArchiveRespVO()
                .setId(archive.getId())
                .setBatchExecutionId(archive.getBatchExecutionId())
                .setArtifactType(archive.getArtifactType())
                .setArchiveVersion(archive.getArchiveVersion())
                .setArchiveStatus(archive.getArchiveStatus())
                .setFileName(archive.getFileName())
                .setFileSize(archive.getFileSize())
                .setContentHash(archive.getContentHash())
                .setGeneratedAt(archive.getGeneratedAt());
    }

    private EdhrBatchExecutionReviewTimelineRespVO.TaskEvent toTaskEvent(MesProEdhrBatchExecutionTaskDO task) {
        return new EdhrBatchExecutionReviewTimelineRespVO.TaskEvent()
                .setTaskId(task.getId())
                .setRouteProcessSort(task.getRouteProcessSort())
                .setProcessCode(task.getProcessCode())
                .setProcessName(task.getProcessName())
                .setBatchRecordReportId(task.getBatchRecordReportId())
                .setBatchRecordReportName(task.getBatchRecordReportName())
                .setExecutionId(task.getExecutionId())
                .setStatus(task.getStatus())
                .setBlockerCode(task.getBlockerCode())
                .setBlockerMessage(task.getBlockerMessage())
                .setOpenedAt(task.getOpenedAt())
                .setSubmittedAt(task.getSubmittedAt())
                .setApprovedAt(task.getApprovedAt());
    }

    private EdhrBatchExecutionReviewTimelineRespVO.SignatureRecord toSignatureRecord(
            MesProEdhrBatchExecutionSignatureDO signature) {
        return new EdhrBatchExecutionReviewTimelineRespVO.SignatureRecord()
                .setId(signature.getId())
                .setActorId(signature.getActorId())
                .setActorName(signature.getActorName())
                .setActionType(signature.getActionType())
                .setSignatureMode(signature.getSignatureMode())
                .setPasswordVerified(signature.getPasswordVerified())
                .setComment(signature.getComment())
                .setAggregateHash(signature.getAggregateHash())
                .setSignedAt(signature.getSignedAt());
    }

    private EdhrBatchExecutionReviewTimelineRespVO.SignatureRecord toExecutionSignatureRecord(
            MesProBatchRecordExecutionSignatureDO signature, MesProBatchRecordExecutionDO execution) {
        return new EdhrBatchExecutionReviewTimelineRespVO.SignatureRecord()
                .setId(signature.getId())
                .setExecutionId(execution.getId())
                .setExecutionCode(execution.getExecutionCode())
                .setActorId(signature.getActorId())
                .setActorName(signature.getActorName())
                .setActionType(signature.getActionType())
                .setSignatureMode(signature.getSignatureMode())
                .setPasswordVerified(signature.getPasswordVerified())
                .setComment(StrUtil.blankToDefault(signature.getComment(), signature.getReason()))
                .setSignedAt(signature.getSignedAt());
    }

    private EdhrBatchExecutionReviewTimelineRespVO.ExecutionReview toExecutionReview(
            MesProEdhrBatchExecutionTaskDO task) {
        if (task.getExecutionId() == null) {
            return null;
        }
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(task.getExecutionId());
        if (execution == null) {
            return null;
        }
        List<MesProBatchRecordExecutionSignatureDO> executionSignatures =
                executionSignatureMapper.selectTimelineListByExecutionId(execution.getId());
        List<MesProBatchRecordExecutionFieldAuditBatchDO> auditBatches =
                fieldAuditBatchMapper.selectListByExecutionId(execution.getId());
        MesProBatchRecordApprovalSnapshotDO approvalSnapshot =
                approvalSnapshotMapper.selectByExecutionId(execution.getId());
        MesProBatchRecordDomainTraceSnapshotDO domainTraceSnapshot =
                domainTraceSnapshotMapper.selectLatestByExecutionId(execution.getId());
        return new EdhrBatchExecutionReviewTimelineRespVO.ExecutionReview()
                .setTaskId(task.getId())
                .setRouteProcessSort(task.getRouteProcessSort())
                .setProcessCode(task.getProcessCode())
                .setProcessName(task.getProcessName())
                .setBatchRecordReportId(task.getBatchRecordReportId())
                .setBatchRecordReportName(task.getBatchRecordReportName())
                .setExecutionId(execution.getId())
                .setExecutionCode(execution.getExecutionCode())
                .setStatus(execution.getStatus())
                .setSubmittedAt(execution.getSubmittedAt())
                .setApprovedAt(execution.getApprovedAt())
                .setFormViewModel(new EdhrBatchExecutionReviewTimelineRespVO.FormViewModel()
                        .setSheetLayoutJson(execution.getSheetLayoutJson())
                        .setMetaJson(execution.getMetaJson())
                        .setExecutionSnapshotJson(execution.getExecutionSnapshotJson())
                        .setCellValuesJson(execution.getCellValuesJson())
                        .setRemark(execution.getRemark())
                        .setSignatureCellMarkers(resolveSignatureCellMarkers(execution, task)))
                .setFieldAuditSummary(toFieldAuditSummary(execution, auditBatches))
                .setSignatureSummary(toSignatureSummary(executionSignatures))
                .setSignatureRecords(executionSignatures.stream()
                        .map(signature -> toExecutionSignatureRecord(signature, execution))
                        .toList())
                .setApprovalSummary(toApprovalSummary(task, execution, approvalSnapshot, executionSignatures))
                .setDomainTraceSummary(toDomainTraceSummary(execution, domainTraceSnapshot));
    }

    private List<EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker> resolveSignatureCellMarkers(
            MesProBatchRecordExecutionDO execution,
            MesProEdhrBatchExecutionTaskDO task) {
        List<EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker> snapshotMarkers =
                extractSignatureCellMarkers(execution.getExecutionSnapshotJson());
        if (!snapshotMarkers.isEmpty()) {
            return snapshotMarkers;
        }
        if (StrUtil.isBlank(task.getBatchRecordReportId())) {
            return List.of();
        }
        MesProBatchRecordReportDO report = reportMapper.selectByReportId(task.getBatchRecordReportId());
        if (report == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_NOT_EXISTS);
        }
        String reportJson = jimuReportGateway.getReportJson(report.getReportId());
        if (StrUtil.isBlank(reportJson)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_LINKED_REPORT_MISSING,
                    report.getReportId());
        }
        return extractSignatureCellMarkers(reportJson);
    }

    private List<EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker> extractSignatureCellMarkers(String rawJson) {
        if (StrUtil.isBlank(rawJson)) {
            return List.of();
        }
        JSONObject root = JSON.parseObject(rawJson);
        JSONObject layout = root.getJSONObject("layout");
        JSONObject rows = layout == null ? root.getJSONObject("rows") : layout.getJSONObject("rows");
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        List<EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker> markers = new ArrayList<>();
        for (String rowKey : rows.keySet()) {
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null) {
                continue;
            }
            for (String columnKey : cells.keySet()) {
                JSONObject cell = cells.getJSONObject(columnKey);
                JSONObject signature = cell == null ? null : cell.getJSONObject("edhrSignature");
                if (signature == null || !Boolean.TRUE.equals(signature.getBoolean("enabled"))) {
                    continue;
                }
                markers.add(new EdhrBatchExecutionReviewTimelineRespVO.SignatureCellMarker()
                        .setRowIndex(Integer.valueOf(rowKey))
                        .setColumnIndex(Integer.valueOf(columnKey))
                        .setEnabled(true)
                        .setActionType(signature.getString("actionType"))
                        .setLabel(signature.getString("label"))
                        .setDisplayFormat(StrUtil.blankToDefault(signature.getString("displayFormat"),
                                DEFAULT_SIGNATURE_DISPLAY_FORMAT)));
            }
        }
        markers.sort((first, second) -> {
            int rowCompare = Integer.compare(first.getRowIndex(), second.getRowIndex());
            return rowCompare != 0 ? rowCompare : Integer.compare(first.getColumnIndex(), second.getColumnIndex());
        });
        return markers;
    }

    private EdhrBatchExecutionReviewTimelineRespVO.FieldAuditSummary toFieldAuditSummary(
            MesProBatchRecordExecutionDO execution,
            List<MesProBatchRecordExecutionFieldAuditBatchDO> auditBatches) {
        return new EdhrBatchExecutionReviewTimelineRespVO.FieldAuditSummary()
                .setBatchCount(auditBatches.size())
                .setRevision(execution.getFieldAuditRevision())
                .setLastBatchId(execution.getFieldAuditLastBatchId())
                .setHeadHash(execution.getFieldAuditHeadHash());
    }

    private EdhrBatchExecutionReviewTimelineRespVO.SignatureSummary toSignatureSummary(
            List<MesProBatchRecordExecutionSignatureDO> signatures) {
        return new EdhrBatchExecutionReviewTimelineRespVO.SignatureSummary()
                .setTotalCount(signatures.size())
                .setFieldChangeCount((int) signatures.stream().filter(signature ->
                        "FIELD_CHANGE".equals(signature.getActionType())).count())
                .setFormReviewCount((int) signatures.stream().filter(signature ->
                        "FORM_REVIEW".equals(signature.getActionType())).count())
                .setSubmitCount((int) signatures.stream().filter(signature ->
                        "SUBMIT".equals(signature.getActionType())).count())
                .setApproveCount((int) signatures.stream().filter(signature ->
                        "APPROVE".equals(signature.getActionType())).count())
                .setLastSignedAt(signatures.isEmpty() ? null : signatures.get(signatures.size() - 1).getSignedAt());
    }

    private EdhrBatchExecutionReviewTimelineRespVO.ApprovalSummary toApprovalSummary(
            MesProEdhrBatchExecutionTaskDO task,
            MesProBatchRecordExecutionDO execution,
            MesProBatchRecordApprovalSnapshotDO approvalSnapshot,
            List<MesProBatchRecordExecutionSignatureDO> signatures) {
        EdhrBatchExecutionReviewTimelineRespVO.ApprovalRecord approvedRecord = signatures.stream()
                .filter(signature -> "APPROVE".equals(signature.getActionType()))
                .reduce((first, second) -> second)
                .map(signature -> new EdhrBatchExecutionReviewTimelineRespVO.ApprovalRecord()
                        .setExecutionId(execution.getId())
                        .setExecutionCode(execution.getExecutionCode())
                        .setProcessCode(task.getProcessCode())
                        .setProcessName(task.getProcessName())
                        .setActorName(signature.getActorName())
                        .setComment(signature.getComment())
                        .setBpmTaskId(signature.getBpmTaskId())
                        .setBpmTaskName(signature.getBpmTaskName())
                        .setApprovalResult(signature.getApprovalResult())
                        .setSignedAt(signature.getSignedAt()))
                .orElse(null);
        return new EdhrBatchExecutionReviewTimelineRespVO.ApprovalSummary()
                .setProcessInstanceId(execution.getProcessInstanceId())
                .setApprovalSnapshotStatus(approvalSnapshot == null ? null : approvalSnapshot.getApprovalStatus())
                .setCurrentBpmTaskId(approvalSnapshot == null ? null : approvalSnapshot.getCurrentBpmTaskId())
                .setApprovedRecord(approvedRecord);
    }

    private EdhrBatchExecutionReviewTimelineRespVO.DomainTraceSummary toDomainTraceSummary(
            MesProBatchRecordExecutionDO execution,
            MesProBatchRecordDomainTraceSnapshotDO snapshot) {
        return new EdhrBatchExecutionReviewTimelineRespVO.DomainTraceSummary()
                .setSnapshotId(execution.getDomainTraceSnapshotId())
                .setStatus(execution.getDomainTraceStatus())
                .setSnapshotHash(snapshot == null ? null : snapshot.getSnapshotHash())
                .setVerifiedAt(execution.getDomainTraceVerifiedAt());
    }

    private String buildArchiveManifest(MesProEdhrBatchExecutionDO batch) {
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("batchExecutionId", batch.getId());
        manifest.put("batchCode", batch.getBatchCode());
        manifest.put("routeId", batch.getRouteId());
        manifest.put("aggregateHash", batch.getAggregateHash());
        manifest.put("tasks", batchTaskMapper.selectListByBatchExecutionId(batch.getId()).stream()
                .map(task -> {
                    Map<String, Object> taskManifest = new LinkedHashMap<>();
                    taskManifest.put("taskId", task.getId());
                    taskManifest.put("routeProcessId", task.getRouteProcessId());
                    taskManifest.put("executionId", task.getExecutionId());
                    taskManifest.put("status", task.getStatus());
                    return taskManifest;
                })
                .toList());
        return manifest.toString();
    }

    private String buildPdfContent(String manifest) {
        String title = "eDHR Batch Final Archive";
        String hash = DigestUtil.sha256Hex(StrUtil.nullToEmpty(manifest));
        String stream = "BT /F1 10 Tf 40 800 Td (" + escapePdfText(title) + ") Tj 0 -16 Td (manifest hash: "
                + hash + ") Tj ET";
        String[] objects = new String[]{
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
                "<< /Length " + stream.length() + " >>\nstream\n" + stream + "\nendstream"
        };
        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.length; i++) {
            offsets.add(pdf.length());
            pdf.append(i + 1).append(" 0 obj\n").append(objects[i]).append("\nendobj\n");
        }
        int xrefOffset = pdf.length();
        pdf.append("xref\n0 ").append(objects.length + 1).append("\n0000000000 65535 f \n");
        for (Integer offset : offsets) {
            pdf.append(String.format("%010d 00000 n \n", offset));
        }
        pdf.append("trailer\n<< /Size ").append(objects.length + 1).append(" /Root 1 0 R >>\nstartxref\n")
                .append(xrefOffset).append("\n%%EOF\n");
        return pdf.toString();
    }

    private String escapePdfText(String value) {
        return StrUtil.nullToEmpty(value).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private Long currentUserId() {
        Long loginUserId = SecurityFrameworkUtils.getLoginUserId();
        return loginUserId == null ? 0L : loginUserId;
    }
}
