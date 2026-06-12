package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.quartz.core.util.CronUtils;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlActionReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestoreCandidateRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeNightlyReleaseRunRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeNightlyReleaseStatusRespVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.job.JobDO;
import cn.iocoder.yudao.module.infra.dal.mysql.job.JobMapper;
import cn.iocoder.yudao.module.infra.enums.job.JobStatusEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class RuntimeNightlyReleaseServiceImpl implements RuntimeNightlyReleaseService {

    public static final String JOB_HANDLER_NAME = "runtimeNightlyReleaseJob";

    private static final String STATUS_SUCCEEDED = "SUCCEEDED";
    private static final String STATUS_RUNNING = "RUNNING";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_PARTIAL = "PARTIAL";
    private static final String OPERATION_STATUS_SUCCEEDED = "succeeded";
    private static final String OPERATION_STATUS_RUNNING = "running";
    private static final DateTimeFormatter RELEASE_TAG_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd'_nightly_code_only_'HHmmss");
    private static final Duration DEFAULT_POLL_INTERVAL = Duration.ofSeconds(10);
    private static final Duration DEFAULT_STEP_TIMEOUT = Duration.ofHours(3);
    private static final int NIGHTLY_OPERATION_SCAN_LIMIT = 100;
    private static final List<String> DEFAULT_PLAN = List.of(
            "build-release",
            "publish-test",
            "mark-release-tested",
            "promote-backup"
    );

    private final RuntimeControlService runtimeControlService;
    private final RuntimeControlOperationStore operationStore;
    private final RuntimeOpsCandidateService candidateService;
    private final JobMapper jobMapper;
    private final Clock clock;
    private final Duration pollInterval;
    private final Duration stepTimeout;

    @Autowired
    public RuntimeNightlyReleaseServiceImpl(RuntimeControlService runtimeControlService,
                                            RuntimeControlOperationStore operationStore,
                                            RuntimeOpsCandidateService candidateService,
                                            JobMapper jobMapper) {
        this(runtimeControlService, operationStore, candidateService, jobMapper, Clock.systemDefaultZone(),
                DEFAULT_POLL_INTERVAL, DEFAULT_STEP_TIMEOUT);
    }

    RuntimeNightlyReleaseServiceImpl(RuntimeControlService runtimeControlService,
                                     RuntimeControlOperationStore operationStore,
                                     RuntimeOpsCandidateService candidateService,
                                     Clock clock,
                                     Duration pollInterval,
                                     Duration stepTimeout) {
        this(runtimeControlService, operationStore, candidateService, null, clock, pollInterval, stepTimeout);
    }

    RuntimeNightlyReleaseServiceImpl(RuntimeControlService runtimeControlService,
                                     RuntimeControlOperationStore operationStore,
                                     RuntimeOpsCandidateService candidateService,
                                     JobMapper jobMapper,
                                     Clock clock,
                                     Duration pollInterval,
                                     Duration stepTimeout) {
        this.runtimeControlService = Objects.requireNonNull(runtimeControlService, "runtimeControlService");
        this.operationStore = Objects.requireNonNull(operationStore, "operationStore");
        this.candidateService = Objects.requireNonNull(candidateService, "candidateService");
        this.jobMapper = jobMapper;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.pollInterval = Objects.requireNonNull(pollInterval, "pollInterval");
        this.stepTimeout = Objects.requireNonNull(stepTimeout, "stepTimeout");
    }

    @Override
    public RuntimeNightlyReleaseRunResult executeNightlyRelease(String param) {
        failOnOverlappingNightlyRun();

        String releaseTag = RELEASE_TAG_FORMATTER.format(LocalDateTime.now(clock));
        Map<String, String> operationIds = new LinkedHashMap<>();

        RuntimeControlOperationRespVO buildRelease = executeAndWait(buildReleaseRequest(releaseTag));
        operationIds.put("build-release", buildRelease.getOperationId());

        RuntimeControlOperationRespVO publishTest = executeAndWait(publishTestRequest(releaseTag));
        operationIds.put("publish-test", publishTest.getOperationId());

        RuntimeControlRestoreCandidateRespVO recoveryCandidate = latestAvailableRecoveryCandidate();
        RuntimeControlOperationRespVO markTested = executeAndWait(markReleaseTestedRequest(releaseTag, recoveryCandidate));
        operationIds.put("mark-release-tested", markTested.getOperationId());

        RuntimeControlOperationRespVO promoteBackup = executeAndWait(promoteBackupRequest(releaseTag));
        operationIds.put("promote-backup", promoteBackup.getOperationId());

        RuntimeNightlyReleaseRunResult result = new RuntimeNightlyReleaseRunResult();
        result.setStatus(STATUS_SUCCEEDED);
        result.setReleaseTag(releaseTag);
        result.setOperationIds(operationIds);
        result.setSummary("夜间定时发布完成：" + releaseTag);
        return result;
    }

    @Override
    public RuntimeNightlyReleaseStatusRespVO getStatus() {
        RuntimeNightlyReleaseStatusRespVO status = new RuntimeNightlyReleaseStatusRespVO();
        status.setDefaultPlan(DEFAULT_PLAN);
        if (jobMapper != null) {
            JobDO job = jobMapper.selectByHandlerName(JOB_HANDLER_NAME);
            if (job != null) {
                status.setStatus(job.getStatus());
                status.setEnabled(JobStatusEnum.NORMAL.getStatus().equals(job.getStatus()));
                status.setCronExpression(job.getCronExpression());
                if (StrUtil.isNotBlank(job.getCronExpression()) && CronUtils.isValid(job.getCronExpression())) {
                    status.setNextRunTimes(CronUtils.getNextTimes(job.getCronExpression(), 3));
                }
            }
        }
        if (status.getEnabled() == null) {
            status.setEnabled(false);
        }
        status.setLastRun(findLastRun());
        return status;
    }

    private void failOnOverlappingNightlyRun() {
        List<RuntimeControlOperationRespVO> runningOperations = operationStore.listLatest(NIGHTLY_OPERATION_SCAN_LIMIT).stream()
                .filter(operation -> JOB_HANDLER_NAME.equals(operation.getRequestedBy()))
                .filter(operation -> OPERATION_STATUS_RUNNING.equals(operation.getStatus()))
                .filter(operation -> DEFAULT_PLAN.contains(operation.getAction()))
                .toList();
        if (!runningOperations.isEmpty()) {
            throw new IllegalStateException("夜间定时发布仍有 operation 运行中：" + runningOperations.get(0).getOperationId());
        }
    }

    private RuntimeControlOperationRespVO executeAndWait(RuntimeControlActionReqVO reqVO) {
        RuntimeControlOperationRespVO operation = runtimeControlService.executeAction(reqVO, JOB_HANDLER_NAME);
        RuntimeControlOperationRespVO finalOperation = waitForOperation(operation.getOperationId());
        if (!OPERATION_STATUS_SUCCEEDED.equals(finalOperation.getStatus())) {
            throw new IllegalStateException(reqVO.getAction() + " operation 未成功："
                    + operationFailureDetail(finalOperation));
        }
        return finalOperation;
    }

    private RuntimeControlOperationRespVO waitForOperation(String operationId) {
        long deadline = clock.millis() + stepTimeout.toMillis();
        while (true) {
            RuntimeControlOperationRespVO operation = operationStore.findById(operationId);
            if (operation == null) {
                throw new IllegalStateException("operation 不存在：" + operationId);
            }
            if (OPERATION_STATUS_SUCCEEDED.equals(operation.getStatus())) {
                return operation;
            }
            if (!OPERATION_STATUS_RUNNING.equals(operation.getStatus())) {
                return operation;
            }
            if (clock.millis() >= deadline) {
                throw new IllegalStateException(operation.getAction() + " operation 等待超时："
                        + operationFailureDetail(operation));
            }
            if (!pollInterval.isZero() && !pollInterval.isNegative()) {
                ThreadUtil.sleep(pollInterval.toMillis());
            }
        }
    }

    private String operationFailureDetail(RuntimeControlOperationRespVO operation) {
        return "operationId=" + operation.getOperationId()
                + ", status=" + operation.getStatus()
                + ", logPath=" + StrUtil.blankToDefault(operation.getResultLogPath(), "-")
                + ", summary=" + StrUtil.blankToDefault(operation.getSummary(), "-");
    }

    private RuntimeControlRestoreCandidateRespVO latestAvailableRecoveryCandidate() {
        return candidateService.listRestoreCandidates().stream()
                .filter(candidate -> "AVAILABLE".equals(candidate.getStatus()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("selectedRecoverySetCandidateId 缺少可用恢复集候选"));
    }

    private RuntimeControlActionReqVO buildReleaseRequest(String releaseTag) {
        RuntimeControlActionReqVO reqVO = baseRequest("build-release", releaseTag);
        reqVO.setPublishScope(RuntimeControlOperationAction.PUBLISH_SCOPE_CODE_ONLY);
        reqVO.setIncludeOnlyOffice(false);
        reqVO.setIncludeShowroomBuildPackage(false);
        reqVO.setEnableSmartReleaseReport(false);
        return reqVO;
    }

    private RuntimeControlActionReqVO publishTestRequest(String releaseTag) {
        return baseRequest("publish-test", releaseTag);
    }

    private RuntimeControlActionReqVO markReleaseTestedRequest(String releaseTag,
                                                               RuntimeControlRestoreCandidateRespVO recoveryCandidate) {
        RuntimeControlActionReqVO reqVO = baseRequest("mark-release-tested", releaseTag);
        reqVO.setTestConclusion("夜间定时发布测试服健康检查通过，允许上线备份服务器：" + releaseTag);
        reqVO.setSelectedRecoverySetCandidateId(recoveryCandidate.getCandidateId());
        return reqVO;
    }

    private RuntimeControlActionReqVO promoteBackupRequest(String releaseTag) {
        RuntimeControlActionReqVO reqVO = baseRequest("promote-backup", releaseTag);
        reqVO.setProdConfirmText("PROD");
        return reqVO;
    }

    private RuntimeControlActionReqVO baseRequest(String action, String releaseTag) {
        RuntimeControlActionReqVO reqVO = new RuntimeControlActionReqVO();
        reqVO.setAction(action);
        reqVO.setReleaseTag(releaseTag);
        reqVO.setReason("夜间定时发布：" + action + " " + releaseTag);
        return reqVO;
    }

    private RuntimeNightlyReleaseRunRespVO findLastRun() {
        List<RuntimeControlOperationRespVO> nightlyOperations = operationStore.listLatest(NIGHTLY_OPERATION_SCAN_LIMIT).stream()
                .filter(operation -> JOB_HANDLER_NAME.equals(operation.getRequestedBy()))
                .filter(operation -> DEFAULT_PLAN.contains(operation.getAction()))
                .toList();
        if (nightlyOperations.isEmpty()) {
            return null;
        }
        RuntimeControlOperationRespVO latest = nightlyOperations.get(0);
        String releaseTag = latest.getParameters() == null ? "" : StrUtil.blankToDefault(latest.getParameters().get("releaseTag"), "");
        List<RuntimeControlOperationRespVO> sameRun = StrUtil.isBlank(releaseTag)
                ? List.of(latest)
                : nightlyOperations.stream()
                .filter(operation -> releaseTag.equals(operation.getParameters() == null
                        ? null : operation.getParameters().get("releaseTag")))
                .toList();

        Map<String, String> operationIds = new LinkedHashMap<>();
        sameRun.forEach(operation -> operationIds.putIfAbsent(operation.getAction(), operation.getOperationId()));

        RuntimeNightlyReleaseRunRespVO run = new RuntimeNightlyReleaseRunRespVO();
        run.setReleaseTag(releaseTag);
        run.setOperationIds(operationIds);
        run.setRequestedAt(latest.getRequestedAt());
        run.setStatus(resolveRunStatus(sameRun));
        run.setSummary(latest.getSummary());
        sameRun.stream()
                .filter(operation -> !OPERATION_STATUS_SUCCEEDED.equals(operation.getStatus())
                        && !OPERATION_STATUS_RUNNING.equals(operation.getStatus()))
                .findFirst()
                .ifPresent(operation -> run.setFailureReason(operation.getSummary()));
        return run;
    }

    private String resolveRunStatus(List<RuntimeControlOperationRespVO> operations) {
        if (operations.stream().anyMatch(operation -> OPERATION_STATUS_RUNNING.equals(operation.getStatus()))) {
            return STATUS_RUNNING;
        }
        if (operations.stream().anyMatch(operation -> !OPERATION_STATUS_SUCCEEDED.equals(operation.getStatus()))) {
            return STATUS_FAILED;
        }
        return operations.size() >= DEFAULT_PLAN.size() ? STATUS_SUCCEEDED : STATUS_PARTIAL;
    }
}
