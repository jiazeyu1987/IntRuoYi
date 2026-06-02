package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDistributionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryPermissionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryTrainingRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileNasTransferTaskDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileNasTransferTaskItemDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryDistributionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryPermissionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryTrainingRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileNasTransferTaskItemMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileNasTransferTaskMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFilePreviewKindEnum;
import cn.iocoder.yudao.module.dcc.service.permission.DccNasPermissionSnapshotCaptureService;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.infra.service.file.NasAclReadResult;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import cn.iocoder.yudao.module.infra.service.file.NasFileReadResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Service
@Validated
@Slf4j
public class DccControlledFileNasTransferServiceImpl implements DccControlledFileNasTransferService {

    public static final String TASK_STATUS_WAITING = "WAITING";
    public static final String TASK_STATUS_RUNNING = "RUNNING";
    public static final String TASK_STATUS_COMPLETED = "COMPLETED";
    public static final String TASK_STATUS_FAILED = "FAILED";
    public static final String TASK_STATUS_CANCELLING = "CANCELLING";
    public static final String TASK_STATUS_CANCELLED = "CANCELLED";
    public static final String ITEM_STATUS_WAITING = "WAITING";
    public static final String ITEM_STATUS_RUNNING = "RUNNING";
    public static final String ITEM_STATUS_COMPLETED = "COMPLETED";
    public static final String ITEM_STATUS_FAILED = "FAILED";
    public static final String ITEM_STATUS_CANCELLED = "CANCELLED";
    public static final String ITEM_TYPE_DIRECTORY = "DIRECTORY";
    public static final String ITEM_TYPE_FILE = "FILE";
    static final String OUTCOME_CREATED = "CREATED";
    static final String OUTCOME_REUSED = "REUSED";
    private static final int TASK_RETRY_DELAY_SECONDS = 30;
    private static final String ORIGINAL_DIRECTORY = "dcc/original";
    private static final String DIRECTORY_CODE_PREFIX = "NASDIR-";
    private static final String CATEGORY_CODE_PREFIX = "NASCAT-";
    private static final String CATEGORY_SOURCE = "NAS_TRANSFER";
    private static final int FILE_NUMBER_MAX_LENGTH = 64;
    private static final int FILE_NUMBER_HASH_LENGTH = 12;
    private static final int DATABASE_ERROR_MESSAGE_MAX_LENGTH = 512;
    private static final String DATABASE_ERROR_MESSAGE_TRUNCATED_SUFFIX = "...[truncated]";
    private static final String CANCEL_REASON = "Stopped before deleting DCC directory subtree";

    @Resource
    private NasBrowserService nasBrowserService;
    @Resource
    private FileService fileService;
    @Resource
    private DccControlledFileWorkflowService workflowService;
    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccDirectoryAccessRuleMapper directoryAccessRuleMapper;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryDirectoryBindingMapper categoryDirectoryBindingMapper;
    @Resource
    private DccFileCategoryPermissionRuleMapper permissionRuleMapper;
    @Resource
    private DccFileCategoryDistributionRuleMapper distributionRuleMapper;
    @Resource
    private DccFileCategoryTrainingRuleMapper trainingRuleMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccControlledFileNasTransferFailureReportService failureReportService;
    @Resource
    private DccControlledFileNasTransferTaskMapper taskMapper;
    @Resource
    private DccControlledFileNasTransferTaskItemMapper taskItemMapper;
    @Resource
    private DccNasPermissionSnapshotCaptureService snapshotCaptureService;
    @Resource
    private PlatformTransactionManager transactionManager;

    private final ReentrantLock schedulerLock = new ReentrantLock();

    @Override
    public DccControlledFileNasTransferRespVO transfer(Long userId, DccControlledFileNasTransferReqVO reqVO) {
        requireTemplateCategory(reqVO.getTemplateCategoryId());
        if (taskMapper.selectActiveTask() != null) {
            DccControlledFileNasTransferTaskDO activeTask = taskMapper.selectActiveTask();
            throw new IllegalStateException("nas transfer task already active: " + activeTask.getId());
        }
        List<String> collapsedRoots = collapseSelectedRoots(reqVO.getSelectedNasPaths());
        if (collapsedRoots.isEmpty()) {
            throw new IllegalStateException("selected nas paths empty after normalization");
        }
        Long taskId = createTask(userId, reqVO, collapsedRoots);
        triggerTaskAsync(TenantContextHolder.getRequiredTenantId());
        return getTask(userId, taskId);
    }

    @Override
    public DccControlledFileNasTransferRespVO getTask(Long userId, Long taskId) {
        return buildTaskResponse(requireOwnedTask(userId, taskId));
    }

    @Override
    public void recoverInterruptedTasksOnStartup() {
        LocalDateTime nextCheckAt = nextScheduledCheckTime();
        int recoveredTaskCount = taskMapper.recoverRunningTasksToWaiting(nextCheckAt);
        int recoveredItemCount = 0;
        for (DccControlledFileNasTransferTaskDO task : taskMapper.selectUnfinishedTasks()) {
            recoveredItemCount += taskItemMapper.recoverRunningItemsToWaiting(task.getId());
        }
        if (recoveredTaskCount > 0) {
            log.info("[recoverInterruptedTasksOnStartup][recoveredTaskCount({})][nextCheckAt({})]",
                    recoveredTaskCount, nextCheckAt);
        }
        if (recoveredItemCount > 0) {
            log.info("[recoverInterruptedTasksOnStartup][recoveredItemCount({})]", recoveredItemCount);
        }
    }

    @Override
    public void processWaitingTasks() {
        if (!schedulerLock.tryLock()) {
            return;
        }
        try {
            for (DccControlledFileNasTransferTaskDO task : taskMapper.selectWaitingTasks(LocalDateTime.now())) {
                try {
                    executeTask(task.getId());
                } catch (RuntimeException exception) {
                    log.error("[processWaitingTasks][taskId({}) DCC NAS transfer task execution failed]",
                            task.getId(), exception);
                }
            }
        } finally {
            schedulerLock.unlock();
        }
    }

    private Long createTask(Long userId, DccControlledFileNasTransferReqVO reqVO, List<String> collapsedRoots) {
        return tx().execute(status -> {
            DccControlledFileNasTransferTaskDO task = DccControlledFileNasTransferTaskDO.builder()
                    .operatorUserId(userId)
                    .templateCategoryId(reqVO.getTemplateCategoryId())
                    .effectiveDate(reqVO.getEffectiveDate())
                    .selectedNasPathsJson(JsonUtils.toJsonString(collapsedRoots))
                    .status(TASK_STATUS_WAITING)
                    .build();
            taskMapper.insert(task);
            Map<String, Long> insertedItemIds = new LinkedHashMap<>();
            for (String rootPath : collapsedRoots) {
                Long parentItemId = null;
                StringBuilder builtPath = new StringBuilder();
                for (String segment : rootPath.split("/")) {
                    if (builtPath.length() > 0) {
                        builtPath.append('/');
                    }
                    builtPath.append(segment);
                    String currentPath = builtPath.toString();
                    Long existingItemId = insertedItemIds.get(currentPath);
                    if (existingItemId != null) {
                        parentItemId = existingItemId;
                        continue;
                    }
                    DccControlledFileNasTransferTaskItemDO item = DccControlledFileNasTransferTaskItemDO.builder()
                            .taskId(task.getId())
                            .parentItemId(parentItemId)
                            .itemType(ITEM_TYPE_DIRECTORY)
                            .nasPath(currentPath)
                            .itemName(segment)
                            .status(ITEM_STATUS_WAITING)
                            .attemptCount(0)
                            .previewDownloadOnly(Boolean.FALSE)
                            .build();
                    taskItemMapper.insert(item);
                    insertedItemIds.put(currentPath, item.getId());
                    parentItemId = item.getId();
                }
            }
            return task.getId();
        });
    }

    private void triggerTaskAsync(Long tenantId) {
        CompletableFuture.runAsync(() -> TenantUtils.execute(tenantId, () -> {
            try {
                processWaitingTasks();
            } catch (RuntimeException exception) {
                log.error("[triggerTaskAsync][tenantId({}) DCC NAS transfer async execution failed]", tenantId, exception);
            }
        }));
    }

    private void executeTask(Long taskId) {
        DccControlledFileNasTransferTaskDO task = taskMapper.selectById(taskId);
        if (task == null || TASK_STATUS_COMPLETED.equals(task.getStatus())
                || TASK_STATUS_FAILED.equals(task.getStatus())
                || TASK_STATUS_CANCELLED.equals(task.getStatus())) {
            return;
        }
        if (taskMapper.claimWaitingTask(taskId, LocalDateTime.now()) == 0) {
            return;
        }

        Snapshot snapshot = Snapshot.load(
                directoryMapper.selectList(),
                directoryAccessRuleMapper.selectList(),
                categoryMapper.selectList(),
                categoryDirectoryBindingMapper.selectList(),
                permissionRuleMapper.selectList(),
                distributionRuleMapper.selectList(),
                trainingRuleMapper.selectList(),
                routeMapper.selectList(),
                routeNodeMapper.selectList()
        );
        TaskRuntime runtime = TaskRuntime.fromItems(taskItemMapper.selectListByTaskId(taskId));
        DccFileCategoryDO templateCategory;
        try {
            templateCategory = requireTemplateCategory(task.getTemplateCategoryId());
        } catch (RuntimeException exception) {
            log.error("[executeTask][taskId({}) DCC NAS transfer template category validation failed]",
                    taskId, exception);
            markTaskFailed(taskId, resolveThrowableMessage(exception));
            return;
        }

        try {
            while (true) {
                if (isTaskCancelling(taskId)) {
                    markTaskCancelled(taskId, CANCEL_REASON);
                    return;
                }
                DccControlledFileNasTransferTaskItemDO nextItem = taskItemMapper.selectFirstWaitingItemByTaskId(taskId);
                if (nextItem == null) {
                    if (isTaskCancelling(taskId)) {
                        markTaskCancelled(taskId, CANCEL_REASON);
                    } else {
                        finalizeTask(taskId);
                    }
                    return;
                }
                if (ITEM_TYPE_DIRECTORY.equals(nextItem.getItemType())) {
                    processDirectoryItem(nextItem, snapshot, runtime);
                } else {
                    processFileItem(task, nextItem, templateCategory, snapshot);
                }
            }
        } catch (RuntimeException exception) {
            log.error("[executeTask][taskId({}) DCC NAS transfer task failed]", taskId, exception);
            markTaskFailed(taskId, resolveThrowableMessage(exception));
        }
    }

    private void processDirectoryItem(DccControlledFileNasTransferTaskItemDO item,
                                      Snapshot snapshot,
                                      TaskRuntime runtime) {
        if (taskItemMapper.claimWaitingItem(item.getId()) == 0) {
            return;
        }
        NasAclReadResult acl;
        try {
            acl = nasBrowserService.readDirectoryAcl(item.getNasPath());
        } catch (Exception exception) {
            markItemFailed(item.getId(), "acl", resolveThrowableMessage(exception));
            return;
        }

        FileNasListRespVO listing;
        try {
            listing = nasBrowserService.listFiles(item.getNasPath());
        } catch (Exception exception) {
            markItemFailed(item.getId(), "list", resolveThrowableMessage(exception));
            return;
        }

        List<PendingChildItem> childItems = new ArrayList<>();
        Set<String> knownOrQueuedNasPaths = new HashSet<>(runtime.knownNasPaths());
        for (FileNasListRespVO.Item child : listing.getItems()) {
            String childPath = normalizePath(child.getPath());
            if (StrUtil.isBlank(childPath) || !knownOrQueuedNasPaths.add(childPath)) {
                continue;
            }
            childItems.add(new PendingChildItem(
                    Boolean.TRUE.equals(child.getDir()) ? ITEM_TYPE_DIRECTORY : ITEM_TYPE_FILE,
                    childPath,
                    StrUtil.blankToDefault(StrUtil.trimToEmpty(child.getName()), lastPathSegment(childPath))
            ));
        }

        List<String> insertedPaths = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        try {
            tx().executeWithoutResult(status -> {
                DccControlledFileNasTransferTaskItemDO current = taskItemMapper.selectById(item.getId());
                DirectoryResolution directoryResolution = resolveDirectoryForItem(current, snapshot);
                current.setResolvedDirectoryId(directoryResolution.directory().getId());
                current.setDirectoryOutcome(directoryResolution.outcome());
                snapshotCaptureService.captureDirectorySnapshot(current.getTaskId(), current.getId(),
                        current.getNasPath(), directoryResolution.directory().getId(), acl);
                current.setStatus(ITEM_STATUS_COMPLETED);
                current.setAttemptCount(incrementCount(current.getAttemptCount()));
                current.setLastAttemptAt(now);
                current.setCompletedAt(now);
                current.setFailureStage(null);
                current.setLastError(null);
                taskItemMapper.updateById(current);
                for (PendingChildItem childItem : childItems) {
                    DccControlledFileNasTransferTaskItemDO child = DccControlledFileNasTransferTaskItemDO.builder()
                            .taskId(current.getTaskId())
                            .parentItemId(current.getId())
                            .itemType(childItem.itemType())
                            .nasPath(childItem.nasPath())
                            .itemName(childItem.itemName())
                            .status(ITEM_STATUS_WAITING)
                            .attemptCount(0)
                            .previewDownloadOnly(Boolean.FALSE)
                            .build();
                    taskItemMapper.insert(child);
                    insertedPaths.add(childItem.nasPath());
                }
            });
        } catch (RuntimeException exception) {
            markItemFailed(item.getId(), "directory", resolveThrowableMessage(exception));
            return;
        }

        runtime.knownNasPaths().addAll(insertedPaths);
    }

    private void processFileItem(DccControlledFileNasTransferTaskDO task,
                                 DccControlledFileNasTransferTaskItemDO item,
                                 DccFileCategoryDO templateCategory,
                                 Snapshot snapshot) {
        if (taskItemMapper.claimWaitingItem(item.getId()) == 0) {
            return;
        }
        DccControlledFileNasTransferTaskItemDO parentDirectoryItem = taskItemMapper.selectById(item.getParentItemId());
        if (parentDirectoryItem == null || parentDirectoryItem.getResolvedDirectoryId() == null) {
            markItemFailed(item.getId(), "directory",
                    "parent directory item unresolved: " + item.getParentItemId());
            return;
        }

        NasFileReadResult sourceFile;
        try {
            sourceFile = nasBrowserService.readFile(item.getNasPath());
        } catch (Exception exception) {
            markItemFailed(item.getId(), "read", resolveThrowableMessage(exception));
            return;
        }

        DccControlledFilePreviewKindEnum previewKind = DccControlledFilePreviewKindEnum.resolve(
                sourceFile.name(), sourceFile.contentType());
        LocalDateTime now = LocalDateTime.now();
        try {
            ensureParentCategoryForFileItem(item, templateCategory, snapshot);
        } catch (RuntimeException exception) {
            markItemFailed(item.getId(), "category", resolveThrowableMessage(exception));
            return;
        }
        try {
            tx().executeWithoutResult(status -> {
                DccControlledFileNasTransferTaskItemDO current = taskItemMapper.selectById(item.getId());
                DccControlledFileNasTransferTaskItemDO latestParent = taskItemMapper.selectById(item.getParentItemId());
                if (latestParent == null || latestParent.getResolvedDirectoryId() == null) {
                    throw new IllegalStateException("parent directory item unresolved: " + item.getParentItemId());
                }
                if (latestParent.getResolvedCategoryId() == null) {
                    throw new IllegalStateException("parent category item unresolved: " + item.getParentItemId());
                }
                if (!snapshot.directoriesById().containsKey(latestParent.getResolvedDirectoryId())) {
                    throw new IllegalStateException("dcc directory missing: " + latestParent.getResolvedDirectoryId());
                }
                Long originalFileId = fileService.createFileAndReturnId(
                        sourceFile.bytes(),
                        sourceFile.name(),
                        ORIGINAL_DIRECTORY,
                        sourceFile.contentType()
                );
                DccControlledFileSubmitReqVO submitReqVO = new DccControlledFileSubmitReqVO();
                submitReqVO.setCategoryId(latestParent.getResolvedCategoryId());
                submitReqVO.setDirectoryId(latestParent.getResolvedDirectoryId());
                submitReqVO.setOriginalFileId(originalFileId);
                submitReqVO.setFileName(sourceFile.name());
                submitReqVO.setFileNumber(fileNumberOf(sourceFile.name(), item.getNasPath()));
                submitReqVO.setVersionNo("V1.0");
                submitReqVO.setEffectiveDate(task.getEffectiveDate());
                submitReqVO.setRemark("NAS transfer source: " + item.getNasPath());
                workflowService.submitControlledFileWithoutApproval(task.getOperatorUserId(), submitReqVO);

                current.setStatus(ITEM_STATUS_COMPLETED);
                current.setAttemptCount(incrementCount(current.getAttemptCount()));
                current.setLastAttemptAt(now);
                current.setCompletedAt(now);
                current.setFailureStage(null);
                current.setLastError(null);
                current.setPreviewDownloadOnly(previewKind == DccControlledFilePreviewKindEnum.DOWNLOAD_ONLY);
                taskItemMapper.updateById(current);
            });
        } catch (ServiceException exception) {
            markItemFailed(item.getId(), "submit", resolveThrowableMessage(exception));
        } catch (RuntimeException exception) {
            markItemFailed(item.getId(), "submit", resolveThrowableMessage(exception));
        }
    }

    private Long ensureParentCategoryForFileItem(DccControlledFileNasTransferTaskItemDO item,
                                                 DccFileCategoryDO templateCategory,
                                                 Snapshot snapshot) {
        Long categoryId = tx().execute(status -> {
            DccControlledFileNasTransferTaskItemDO latestParent = taskItemMapper.selectById(item.getParentItemId());
            if (latestParent == null || latestParent.getResolvedDirectoryId() == null) {
                throw new IllegalStateException("parent directory item unresolved: " + item.getParentItemId());
            }
            if (latestParent.getResolvedCategoryId() != null) {
                return latestParent.getResolvedCategoryId();
            }
            DccFileDirectoryDO directory = snapshot.directoriesById().get(latestParent.getResolvedDirectoryId());
            if (directory == null) {
                throw new IllegalStateException("dcc directory missing: " + latestParent.getResolvedDirectoryId());
            }
            CategoryResolution categoryResolution = ensureCategoryForDirectory(templateCategory, directory, snapshot);
            latestParent.setResolvedCategoryId(categoryResolution.category().getId());
            latestParent.setCategoryOutcome(categoryResolution.outcome());
            if (taskItemMapper.updateById(latestParent) != 1) {
                throw new IllegalStateException("parent category item update failed: " + item.getParentItemId());
            }
            return categoryResolution.category().getId();
        });
        if (categoryId == null) {
            throw new IllegalStateException("parent category item unresolved: " + item.getParentItemId());
        }
        return categoryId;
    }

    private void finalizeTask(Long taskId) {
        DccControlledFileNasTransferTaskDO current = taskMapper.selectById(taskId);
        if (current == null) {
            return;
        }
        snapshotCaptureService.completeSnapshotForTask(taskId);
        current.setStatus(TASK_STATUS_COMPLETED);
        current.setCompletedAt(LocalDateTime.now());
        current.setNextCheckAt(null);
        DccControlledFileNasTransferRespVO response = buildTaskResponse(current);
        refreshFailureReport(current, response);
        taskMapper.updateById(current);
    }

    private boolean isTaskCancelling(Long taskId) {
        DccControlledFileNasTransferTaskDO current = taskMapper.selectById(taskId);
        return current != null && TASK_STATUS_CANCELLING.equals(current.getStatus());
    }

    private void markTaskCancelled(Long taskId, String reason) {
        DccControlledFileNasTransferTaskDO current = taskMapper.selectById(taskId);
        if (current == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        taskItemMapper.cancelWaitingItemsByTaskId(taskId, now);
        current.setStatus(TASK_STATUS_CANCELLED);
        current.setCompletedAt(now);
        current.setNextCheckAt(null);
        current.setLastFailureMessage(fitDatabaseErrorMessage(reason));
        DccControlledFileNasTransferRespVO response = buildTaskResponse(current);
        refreshFailureReport(current, response);
        taskMapper.updateById(current);
    }

    private void markTaskFailed(Long taskId, String reason) {
        DccControlledFileNasTransferTaskDO current = taskMapper.selectById(taskId);
        if (current == null) {
            return;
        }
        current.setStatus(TASK_STATUS_FAILED);
        current.setCompletedAt(LocalDateTime.now());
        current.setNextCheckAt(null);
        current.setLastFailureMessage(fitDatabaseErrorMessage(reason));
        DccControlledFileNasTransferRespVO response = buildTaskResponse(current);
        refreshFailureReport(current, response);
        taskMapper.updateById(current);
    }

    private void refreshFailureReport(DccControlledFileNasTransferTaskDO task,
                                      DccControlledFileNasTransferRespVO response) {
        if (response.getFailures().isEmpty()) {
            task.setFailureReportPath(null);
            task.setFailureReportGeneratedAt(null);
            task.setFailureReportError(null);
            return;
        }
        try {
            DccControlledFileNasTransferFailureReportService.FailureReport report =
                    failureReportService.write(toReqVO(task), response);
            task.setFailureReportPath(report.path());
            task.setFailureReportGeneratedAt(report.generatedAt());
            task.setFailureReportError(null);
        } catch (Exception exception) {
            task.setFailureReportPath(null);
            task.setFailureReportGeneratedAt(null);
            task.setFailureReportError(fitDatabaseErrorMessage(resolveThrowableMessage(exception)));
        }
    }

    private void markItemFailed(Long itemId, String stage, String reason) {
        LocalDateTime now = LocalDateTime.now();
        tx().executeWithoutResult(status -> {
            DccControlledFileNasTransferTaskItemDO item = taskItemMapper.selectById(itemId);
            if (item == null) {
                return;
            }
            item.setStatus(ITEM_STATUS_FAILED);
            item.setAttemptCount(incrementCount(item.getAttemptCount()));
            item.setFailureStage(stage);
            item.setLastError(fitDatabaseErrorMessage(reason));
            item.setLastAttemptAt(now);
            item.setCompletedAt(now);
            taskItemMapper.updateById(item);
        });
    }

    private DccControlledFileNasTransferRespVO buildTaskResponse(DccControlledFileNasTransferTaskDO task) {
        DccControlledFileNasTransferRespVO response = new DccControlledFileNasTransferRespVO();
        response.setTaskId(task.getId());
        response.setStatus(StrUtil.blankToDefault(task.getStatus(), TASK_STATUS_WAITING));
        response.setSelectedNasPaths(JsonUtils.parseArray(
                StrUtil.blankToDefault(task.getSelectedNasPathsJson(), "[]"), String.class));
        response.setLastFailureMessage(task.getLastFailureMessage());
        response.setCompletedAt(task.getCompletedAt() == null ? null : task.getCompletedAt().toString());
        response.setFailureReportPath(task.getFailureReportPath());
        response.setFailureReportGeneratedAt(task.getFailureReportGeneratedAt());
        response.setFailureReportError(task.getFailureReportError());

        Long taskId = task.getId();
        response.setCreatedDirectoryCount(toIntegerCount(
                taskItemMapper.selectCountByTaskIdAndItemTypeAndDirectoryOutcome(taskId, ITEM_TYPE_DIRECTORY, OUTCOME_CREATED),
                "createdDirectoryCount"));
        response.setReusedDirectoryCount(toIntegerCount(
                taskItemMapper.selectCountByTaskIdAndItemTypeAndDirectoryOutcome(taskId, ITEM_TYPE_DIRECTORY, OUTCOME_REUSED),
                "reusedDirectoryCount"));
        response.setCreatedCategoryCount(toIntegerCount(
                taskItemMapper.selectCountByTaskIdAndItemTypeAndCategoryOutcome(taskId, ITEM_TYPE_DIRECTORY, OUTCOME_CREATED),
                "createdCategoryCount"));
        response.setReusedCategoryCount(toIntegerCount(
                taskItemMapper.selectCountByTaskIdAndItemTypeAndCategoryOutcome(taskId, ITEM_TYPE_DIRECTORY, OUTCOME_REUSED),
                "reusedCategoryCount"));
        response.setCreatedFileCount(toIntegerCount(
                taskItemMapper.selectCompletedFileCountByTaskId(taskId), "createdFileCount"));
        response.setSkippedPreviewOnlyCount(toIntegerCount(
                taskItemMapper.selectPreviewDownloadOnlyCompletedFileCountByTaskId(taskId), "skippedPreviewOnlyCount"));
        response.setRemainingPendingCount(toIntegerCount(
                taskItemMapper.selectPendingItemCountByTaskId(taskId), "remainingPendingCount"));

        List<DccControlledFileNasTransferTaskItemDO> failedItems = taskItemMapper.selectFailedItemsByTaskId(taskId);
        for (DccControlledFileNasTransferTaskItemDO item : failedItems) {
            DccControlledFileNasTransferRespVO.FailureItem failureItem =
                    new DccControlledFileNasTransferRespVO.FailureItem();
            failureItem.setNasPath(item.getNasPath());
            failureItem.setStage(StrUtil.blankToDefault(item.getFailureStage(), "task"));
            failureItem.setReason(StrUtil.blankToDefault(item.getLastError(), "unknown error"));
            response.getFailures().add(failureItem);
        }
        response.setFailedFileCount(toIntegerCount(failedItems.size(), "failedFileCount"));
        return response;
    }

    private Integer toIntegerCount(long value, String fieldName) {
        try {
            return Math.toIntExact(value);
        } catch (ArithmeticException exception) {
            throw new IllegalStateException("nas transfer " + fieldName + " exceeds integer range: " + value,
                    exception);
        }
    }

    private DccControlledFileNasTransferTaskDO requireOwnedTask(Long userId, Long taskId) {
        DccControlledFileNasTransferTaskDO task = taskMapper.selectById(taskId);
        if (task == null || !Objects.equals(task.getOperatorUserId(), userId)) {
            throw new IllegalStateException("nas transfer task not found: " + taskId);
        }
        return task;
    }

    private DccControlledFileNasTransferReqVO toReqVO(DccControlledFileNasTransferTaskDO task) {
        DccControlledFileNasTransferReqVO reqVO = new DccControlledFileNasTransferReqVO();
        reqVO.setSelectedNasPaths(JsonUtils.parseArray(
                StrUtil.blankToDefault(task.getSelectedNasPathsJson(), "[]"), String.class));
        reqVO.setTemplateCategoryId(task.getTemplateCategoryId());
        reqVO.setEffectiveDate(task.getEffectiveDate());
        return reqVO;
    }

    private DccFileCategoryDO requireTemplateCategory(Long templateCategoryId) {
        DccFileCategoryDO category = categoryMapper.selectById(templateCategoryId);
        if (category == null || !Boolean.TRUE.equals(category.getActive())) {
            throw new IllegalStateException("template category missing or inactive: " + templateCategoryId);
        }
        return category;
    }

    private DirectoryResolution resolveDirectoryForItem(DccControlledFileNasTransferTaskItemDO item,
                                                        Snapshot snapshot) {
        if (item.getResolvedDirectoryId() != null) {
            DccFileDirectoryDO existing = snapshot.directoriesById().get(item.getResolvedDirectoryId());
            if (existing != null) {
                return new DirectoryResolution(existing,
                        StrUtil.blankToDefault(item.getDirectoryOutcome(), OUTCOME_REUSED));
            }
        }
        Long parentDirectoryId = null;
        if (item.getParentItemId() != null) {
            DccControlledFileNasTransferTaskItemDO parentItem = taskItemMapper.selectById(item.getParentItemId());
            if (parentItem == null || parentItem.getResolvedDirectoryId() == null) {
                throw new IllegalStateException("parent directory item unresolved: " + item.getParentItemId());
            }
            parentDirectoryId = parentItem.getResolvedDirectoryId();
        }
        List<DccFileDirectoryDO> candidates = snapshot.directoriesByParentAndName()
                .getOrDefault(directoryKey(parentDirectoryId, item.getItemName()), List.of());
        if (candidates.size() > 1) {
            throw new IllegalStateException("duplicate dcc directory: " + item.getNasPath());
        }
        if (candidates.size() == 1) {
            return new DirectoryResolution(candidates.get(0), OUTCOME_REUSED);
        }
        DccFileDirectoryDO created = DccFileDirectoryDO.builder()
                .parentId(parentDirectoryId)
                .code(DIRECTORY_CODE_PREFIX + sha1(item.getNasPath()))
                .name(item.getItemName())
                .active(Boolean.TRUE)
                .sort(snapshot.nextDirectorySort(parentDirectoryId))
                .remark("Created from NAS transfer task")
                .build();
        directoryMapper.insert(created);
        cloneDirectoryAccessRules(parentDirectoryId, created.getId(), snapshot);
        snapshot.addDirectory(created);
        return new DirectoryResolution(created, OUTCOME_CREATED);
    }

    private CategoryResolution ensureCategoryForDirectory(DccFileCategoryDO templateCategory,
                                                          DccFileDirectoryDO directory,
                                                          Snapshot snapshot) {
        List<DccFileCategoryDO> candidates = snapshot.categoriesByDirectoryAndName()
                .getOrDefault(categoryKey(directory.getId(), directory.getName()), List.of());
        if (candidates.size() > 1) {
            throw new IllegalStateException("duplicate dcc category: " + directory.getName());
        }
        if (candidates.size() == 1) {
            return new CategoryResolution(candidates.get(0), directory.getId(), OUTCOME_REUSED);
        }
        String directoryPath = buildDirectoryPath(directory.getId(), snapshot.directoriesById());
        String categoryCode = categoryCodeOf(TenantContextHolder.getTenantId(), directoryPath);
        List<DccFileCategoryDO> codeCandidates = snapshot.categoriesByCode()
                .getOrDefault(categoryCodeKey(categoryCode), List.of());
        if (codeCandidates.size() > 1) {
            throw new IllegalStateException("duplicate dcc category code: " + categoryCode);
        }
        if (codeCandidates.size() == 1) {
            DccFileCategoryDO existing = codeCandidates.get(0);
            if (!Boolean.TRUE.equals(existing.getActive())) {
                throw new IllegalStateException("inactive dcc category code: " + categoryCode);
            }
            Long boundDirectoryId = snapshot.categoryBindingDirectoryId().get(existing.getId());
            if (boundDirectoryId != null && !boundDirectoryId.equals(directory.getId())
                    && snapshot.directoriesById().containsKey(boundDirectoryId)) {
                throw new IllegalStateException("dcc category code already bound: " + categoryCode);
            }
            if (boundDirectoryId == null || !boundDirectoryId.equals(directory.getId())) {
                DccCategoryDirectoryBindingDO binding = DccCategoryDirectoryBindingDO.builder()
                        .categoryId(existing.getId())
                        .directoryId(directory.getId())
                        .active(Boolean.TRUE)
                        .build();
                categoryDirectoryBindingMapper.insert(binding);
                snapshot.addCategory(existing, binding);
            }
            return new CategoryResolution(existing, directory.getId(), OUTCOME_REUSED);
        }
        DccFileCategoryDO created = DccFileCategoryDO.builder()
                .code(categoryCode)
                .name(directory.getName())
                .parentId(null)
                .active(Boolean.TRUE)
                .sort(snapshot.nextCategorySort())
                .source(CATEGORY_SOURCE)
                .remark("Created from NAS transfer task")
                .description(templateCategory.getDescription())
                .distributionRequired(templateCategory.getDistributionRequired())
                .trainingRequired(templateCategory.getTrainingRequired())
                .build();
        categoryMapper.insert(created);
        DccCategoryDirectoryBindingDO binding = DccCategoryDirectoryBindingDO.builder()
                .categoryId(created.getId())
                .directoryId(directory.getId())
                .active(Boolean.TRUE)
                .build();
        categoryDirectoryBindingMapper.insert(binding);
        cloneTemplateGovernance(templateCategory.getId(), created.getId(), snapshot);
        snapshot.addCategory(created, binding);
        return new CategoryResolution(created, directory.getId(), OUTCOME_CREATED);
    }

    private void cloneDirectoryAccessRules(Long parentId, Long newDirectoryId, Snapshot snapshot) {
        if (parentId == null) {
            return;
        }
        List<DccDirectoryAccessRuleDO> parentRules = snapshot.directoryAccessRulesByDirectoryId()
                .getOrDefault(parentId, List.of());
        for (DccDirectoryAccessRuleDO parentRule : parentRules) {
            DccDirectoryAccessRuleDO cloned = DccDirectoryAccessRuleDO.builder()
                    .directoryId(newDirectoryId)
                    .subjectType(parentRule.getSubjectType())
                    .subjectId(parentRule.getSubjectId())
                    .canQuery(parentRule.getCanQuery())
                    .canPreview(parentRule.getCanPreview())
                    .canDownload(parentRule.getCanDownload())
                    .active(parentRule.getActive())
                    .changeReason(parentRule.getChangeReason())
                    .build();
            directoryAccessRuleMapper.insert(cloned);
            snapshot.addDirectoryAccessRule(cloned);
        }
    }

    private void cloneTemplateGovernance(Long templateCategoryId, Long newCategoryId, Snapshot snapshot) {
        for (DccFileCategoryPermissionRuleDO rule : snapshot.permissionRulesByCategoryId()
                .getOrDefault(templateCategoryId, List.of())) {
            permissionRuleMapper.insert(DccFileCategoryPermissionRuleDO.builder()
                    .categoryId(newCategoryId)
                    .actionType(rule.getActionType())
                    .subjectType(rule.getSubjectType())
                    .subjectId(rule.getSubjectId())
                    .active(rule.getActive())
                    .remark(rule.getRemark())
                    .build());
        }
        for (DccFileCategoryDistributionRuleDO rule : snapshot.distributionRulesByCategoryId()
                .getOrDefault(templateCategoryId, List.of())) {
            distributionRuleMapper.insert(DccFileCategoryDistributionRuleDO.builder()
                    .categoryId(newCategoryId)
                    .departmentId(rule.getDepartmentId())
                    .distributionMedium(rule.getDistributionMedium())
                    .active(rule.getActive())
                    .build());
        }
        for (DccFileCategoryTrainingRuleDO rule : snapshot.trainingRulesByCategoryId()
                .getOrDefault(templateCategoryId, List.of())) {
            trainingRuleMapper.insert(DccFileCategoryTrainingRuleDO.builder()
                    .categoryId(newCategoryId)
                    .departmentId(rule.getDepartmentId())
                    .active(rule.getActive())
                    .build());
        }
        for (DccCategoryApprovalRouteDO route : snapshot.routesByCategoryId().getOrDefault(templateCategoryId, List.of())) {
            DccCategoryApprovalRouteDO clonedRoute = DccCategoryApprovalRouteDO.builder()
                    .categoryId(newCategoryId)
                    .versionNo(route.getVersionNo())
                    .active(route.getActive())
                    .effectiveTime(route.getEffectiveTime())
                    .remark(route.getRemark())
                    .build();
            routeMapper.insert(clonedRoute);
            for (DccCategoryApprovalRouteNodeDO node : snapshot.routeNodesByRouteId().getOrDefault(route.getId(), List.of())) {
                routeNodeMapper.insert(DccCategoryApprovalRouteNodeDO.builder()
                        .routeId(clonedRoute.getId())
                        .stageNo(node.getStageNo())
                        .stageCode(node.getStageCode())
                        .stageName(node.getStageName())
                        .stageOrder(node.getStageOrder())
                        .candidateSourceType(node.getCandidateSourceType())
                        .candidateSourceId(node.getCandidateSourceId())
                        .candidateSourceIds(node.getCandidateSourceIds())
                        .approveMethod(node.getApproveMethod())
                        .approveRatio(node.getApproveRatio())
                        .requireAllApprovals(node.getRequireAllApprovals())
                        .required(node.getRequired())
                        .sort(node.getSort())
                        .build());
            }
        }
    }

    private List<String> collapseSelectedRoots(List<String> selectedNasPaths) {
        List<String> normalized = selectedNasPaths.stream()
                .map(this::normalizePath)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .sorted(Comparator.comparingInt(String::length))
                .toList();
        List<String> collapsed = new ArrayList<>();
        for (String candidate : normalized) {
            boolean covered = collapsed.stream()
                    .anyMatch(parent -> candidate.equals(parent) || candidate.startsWith(parent + "/"));
            if (!covered) {
                collapsed.add(candidate);
            }
        }
        return collapsed;
    }

    private String normalizePath(String rawPath) {
        String normalized = StrUtil.trimToEmpty(rawPath).replace("\\", "/");
        List<String> parts = new ArrayList<>();
        for (String token : normalized.split("/")) {
            String clean = StrUtil.trimToEmpty(token);
            if (StrUtil.isBlank(clean) || ".".equals(clean)) {
                continue;
            }
            if ("..".equals(clean)) {
                if (!parts.isEmpty()) {
                    parts.remove(parts.size() - 1);
                }
                continue;
            }
            parts.add(clean);
        }
        return String.join("/", parts);
    }

    private String lastPathSegment(String path) {
        int index = StrUtil.nullToEmpty(path).lastIndexOf('/');
        return index >= 0 ? path.substring(index + 1) : path;
    }

    private String fileNumberOf(String fileName, String nasPath) {
        String cleanName = StrUtil.nullToEmpty(fileName).trim();
        int index = cleanName.lastIndexOf('.');
        String stem = index > 0 ? cleanName.substring(0, index) : cleanName;
        if (stem.length() <= FILE_NUMBER_MAX_LENGTH) {
            return stem;
        }
        String suffix = "-" + sha1(StrUtil.blankToDefault(nasPath, cleanName))
                .substring(0, FILE_NUMBER_HASH_LENGTH);
        int prefixLength = FILE_NUMBER_MAX_LENGTH - suffix.length();
        return stem.substring(0, prefixLength).trim() + suffix;
    }

    private String buildDirectoryPath(Long directoryId, Map<Long, DccFileDirectoryDO> directoriesById) {
        DccFileDirectoryDO current = directoriesById.get(directoryId);
        List<String> reversed = new ArrayList<>();
        while (current != null) {
            reversed.add(current.getName());
            current = current.getParentId() == null ? null : directoriesById.get(current.getParentId());
        }
        List<String> segments = new ArrayList<>(reversed.size());
        for (int i = reversed.size() - 1; i >= 0; i--) {
            segments.add(reversed.get(i));
        }
        return String.join("/", segments);
    }

    private String categoryCodeOf(Long tenantId, String directoryPath) {
        Objects.requireNonNull(tenantId, "tenantId must not be null");
        return CATEGORY_CODE_PREFIX + sha1("tenant:" + tenantId + "|path:" + StrUtil.nullToEmpty(directoryPath));
    }

    private String directoryKey(Long parentId, String name) {
        return String.valueOf(parentId) + "::" + StrUtil.nullToEmpty(name).trim();
    }

    private String categoryKey(Long directoryId, String name) {
        return String.valueOf(directoryId) + "::" + StrUtil.nullToEmpty(name).trim();
    }

    private String categoryCodeKey(String code) {
        return StrUtil.nullToEmpty(code).trim();
    }

    private String resolveThrowableMessage(Throwable throwable) {
        return StrUtil.blankToDefault(throwable.getMessage(), throwable.getClass().getSimpleName());
    }

    private String fitDatabaseErrorMessage(String message) {
        String normalizedMessage = StrUtil.blankToDefault(message, "unknown error");
        if (normalizedMessage.length() <= DATABASE_ERROR_MESSAGE_MAX_LENGTH) {
            return normalizedMessage;
        }
        int contentLength = DATABASE_ERROR_MESSAGE_MAX_LENGTH - DATABASE_ERROR_MESSAGE_TRUNCATED_SUFFIX.length();
        return normalizedMessage.substring(0, contentLength) + DATABASE_ERROR_MESSAGE_TRUNCATED_SUFFIX;
    }

    private String sha1(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8))).toUpperCase();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-1 unavailable", ex);
        }
    }

    private int incrementCount(Integer count) {
        return count == null ? 1 : count + 1;
    }

    private LocalDateTime nextScheduledCheckTime() {
        return LocalDateTime.now().plusSeconds(TASK_RETRY_DELAY_SECONDS);
    }

    private TransactionTemplate tx() {
        return new TransactionTemplate(transactionManager);
    }

    private record PendingChildItem(String itemType, String nasPath, String itemName) {
    }

    private record DirectoryResolution(DccFileDirectoryDO directory, String outcome) {
    }

    private record CategoryResolution(DccFileCategoryDO category, Long directoryId, String outcome) {
    }

    static final class TaskRuntime {
        private final Set<String> knownNasPaths;

        private TaskRuntime(Set<String> knownNasPaths) {
            this.knownNasPaths = knownNasPaths;
        }

        static TaskRuntime fromItems(List<DccControlledFileNasTransferTaskItemDO> items) {
            return new TaskRuntime(items.stream()
                    .map(DccControlledFileNasTransferTaskItemDO::getNasPath)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.toCollection(HashSet::new)));
        }

        Set<String> knownNasPaths() {
            return knownNasPaths;
        }
    }

    static final class Snapshot {
        private final Map<String, List<DccFileDirectoryDO>> directoriesByParentAndName = new LinkedHashMap<>();
        private final Map<Long, DccFileDirectoryDO> directoriesById = new LinkedHashMap<>();
        private final Map<Long, List<DccDirectoryAccessRuleDO>> directoryAccessRulesByDirectoryId = new LinkedHashMap<>();
        private final Map<String, List<DccFileCategoryDO>> categoriesByDirectoryAndName = new LinkedHashMap<>();
        private final Map<Long, DccFileCategoryDO> categoriesById = new LinkedHashMap<>();
        private final Map<String, List<DccFileCategoryDO>> categoriesByCode = new LinkedHashMap<>();
        private final Map<Long, Integer> nextDirectorySortByParent = new HashMap<>();
        private final Map<Long, Long> categoryBindingDirectoryId = new HashMap<>();
        private final Map<Long, List<DccFileCategoryPermissionRuleDO>> permissionRulesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccFileCategoryDistributionRuleDO>> distributionRulesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccFileCategoryTrainingRuleDO>> trainingRulesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccCategoryApprovalRouteDO>> routesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccCategoryApprovalRouteNodeDO>> routeNodesByRouteId = new LinkedHashMap<>();
        private int nextCategorySort;

        static Snapshot load(List<DccFileDirectoryDO> directories,
                             List<DccDirectoryAccessRuleDO> directoryAccessRules,
                             List<DccFileCategoryDO> categories,
                             List<DccCategoryDirectoryBindingDO> bindings,
                             List<DccFileCategoryPermissionRuleDO> permissionRules,
                             List<DccFileCategoryDistributionRuleDO> distributionRules,
                             List<DccFileCategoryTrainingRuleDO> trainingRules,
                             List<DccCategoryApprovalRouteDO> routes,
                             List<DccCategoryApprovalRouteNodeDO> routeNodes) {
            Snapshot snapshot = new Snapshot();
            for (DccFileDirectoryDO directory : directories) {
                snapshot.addDirectory(directory);
            }
            for (DccDirectoryAccessRuleDO rule : directoryAccessRules) {
                snapshot.addDirectoryAccessRule(rule);
            }
            snapshot.nextCategorySort = categories.stream()
                    .map(DccFileCategoryDO::getSort)
                    .filter(Objects::nonNull)
                    .max(Integer::compareTo)
                    .orElse(0);
            Map<Long, Long> bindingMap = bindings.stream()
                    .filter(item -> Boolean.TRUE.equals(item.getActive()))
                    .collect(Collectors.toMap(DccCategoryDirectoryBindingDO::getCategoryId,
                            DccCategoryDirectoryBindingDO::getDirectoryId, (left, right) -> left));
            snapshot.categoryBindingDirectoryId.putAll(bindingMap);
            for (DccFileCategoryDO category : categories) {
                Long directoryId = bindingMap.get(category.getId());
                snapshot.categoriesById.put(category.getId(), category);
                snapshot.categoriesByCode
                        .computeIfAbsent(snapshot.categoryCodeKey(category.getCode()), key -> new ArrayList<>())
                        .add(category);
                if (directoryId == null) {
                    continue;
                }
                snapshot.categoriesByDirectoryAndName
                        .computeIfAbsent(snapshot.categoryKey(directoryId, category.getName()), key -> new ArrayList<>())
                        .add(category);
            }
            for (DccFileCategoryPermissionRuleDO rule : permissionRules) {
                snapshot.permissionRulesByCategoryId.computeIfAbsent(rule.getCategoryId(), key -> new ArrayList<>()).add(rule);
            }
            for (DccFileCategoryDistributionRuleDO rule : distributionRules) {
                snapshot.distributionRulesByCategoryId.computeIfAbsent(rule.getCategoryId(), key -> new ArrayList<>()).add(rule);
            }
            for (DccFileCategoryTrainingRuleDO rule : trainingRules) {
                snapshot.trainingRulesByCategoryId.computeIfAbsent(rule.getCategoryId(), key -> new ArrayList<>()).add(rule);
            }
            for (DccCategoryApprovalRouteDO route : routes) {
                snapshot.routesByCategoryId.computeIfAbsent(route.getCategoryId(), key -> new ArrayList<>()).add(route);
            }
            for (DccCategoryApprovalRouteNodeDO node : routeNodes) {
                snapshot.routeNodesByRouteId.computeIfAbsent(node.getRouteId(), key -> new ArrayList<>()).add(node);
            }
            return snapshot;
        }

        void addDirectory(DccFileDirectoryDO directory) {
            directoriesById.put(directory.getId(), directory);
            directoriesByParentAndName
                    .computeIfAbsent(directoryKey(directory.getParentId(), directory.getName()), key -> new ArrayList<>())
                    .add(directory);
            int nextSort = directory.getSort() == null ? 0 : directory.getSort();
            nextDirectorySortByParent.merge(directory.getParentId(), nextSort, Math::max);
        }

        void addDirectoryAccessRule(DccDirectoryAccessRuleDO rule) {
            directoryAccessRulesByDirectoryId.computeIfAbsent(rule.getDirectoryId(), key -> new ArrayList<>()).add(rule);
        }

        void addCategory(DccFileCategoryDO category, DccCategoryDirectoryBindingDO binding) {
            if (!categoriesById.containsKey(category.getId())) {
                categoriesById.put(category.getId(), category);
                categoriesByCode
                        .computeIfAbsent(categoryCodeKey(category.getCode()), key -> new ArrayList<>())
                        .add(category);
            }
            categoryBindingDirectoryId.put(category.getId(), binding.getDirectoryId());
            categoriesByDirectoryAndName
                    .computeIfAbsent(categoryKey(binding.getDirectoryId(), category.getName()), key -> new ArrayList<>())
                    .add(category);
        }

        int nextDirectorySort(Long parentId) {
            int next = nextDirectorySortByParent.getOrDefault(parentId, 0) + 1;
            nextDirectorySortByParent.put(parentId, next);
            return next;
        }

        int nextCategorySort() {
            nextCategorySort += 1;
            return nextCategorySort;
        }

        Map<String, List<DccFileDirectoryDO>> directoriesByParentAndName() {
            return directoriesByParentAndName;
        }

        Map<Long, DccFileDirectoryDO> directoriesById() {
            return directoriesById;
        }

        Map<Long, List<DccDirectoryAccessRuleDO>> directoryAccessRulesByDirectoryId() {
            return directoryAccessRulesByDirectoryId;
        }

        Map<String, List<DccFileCategoryDO>> categoriesByDirectoryAndName() {
            return categoriesByDirectoryAndName;
        }

        Map<String, List<DccFileCategoryDO>> categoriesByCode() {
            return categoriesByCode;
        }

        Map<Long, Long> categoryBindingDirectoryId() {
            return categoryBindingDirectoryId;
        }

        Map<Long, List<DccFileCategoryPermissionRuleDO>> permissionRulesByCategoryId() {
            return permissionRulesByCategoryId;
        }

        Map<Long, List<DccFileCategoryDistributionRuleDO>> distributionRulesByCategoryId() {
            return distributionRulesByCategoryId;
        }

        Map<Long, List<DccFileCategoryTrainingRuleDO>> trainingRulesByCategoryId() {
            return trainingRulesByCategoryId;
        }

        Map<Long, List<DccCategoryApprovalRouteDO>> routesByCategoryId() {
            return routesByCategoryId;
        }

        Map<Long, List<DccCategoryApprovalRouteNodeDO>> routeNodesByRouteId() {
            return routeNodesByRouteId;
        }

        private String directoryKey(Long parentId, String name) {
            return String.valueOf(parentId) + "::" + StrUtil.nullToEmpty(name).trim();
        }

        private String categoryKey(Long directoryId, String name) {
            return String.valueOf(directoryId) + "::" + StrUtil.nullToEmpty(name).trim();
        }

        private String categoryCodeKey(String code) {
            return StrUtil.nullToEmpty(code).trim();
        }
    }
}
