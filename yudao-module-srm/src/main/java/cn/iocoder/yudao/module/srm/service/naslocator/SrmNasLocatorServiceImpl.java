package cn.iocoder.yudao.module.srm.service.naslocator;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import cn.iocoder.yudao.module.infra.framework.file.core.utils.FileTypeUtils;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import cn.iocoder.yudao.module.infra.service.file.NasConnectionConfig;
import cn.iocoder.yudao.module.infra.service.file.NasSettingsService;
import cn.iocoder.yudao.module.srm.controller.admin.naslocator.vo.SrmNasLocatorFileRespVO;
import cn.iocoder.yudao.module.srm.controller.admin.naslocator.vo.SrmNasLocatorPageReqVO;
import cn.iocoder.yudao.module.srm.controller.admin.naslocator.vo.SrmNasLocatorStatusRespVO;
import cn.iocoder.yudao.module.srm.dal.dataobject.naslocator.SrmNasLocatorEntryDO;
import cn.iocoder.yudao.module.srm.dal.dataobject.naslocator.SrmNasLocatorRefreshTaskDO;
import cn.iocoder.yudao.module.srm.dal.mysql.naslocator.SrmNasLocatorEntryMapper;
import cn.iocoder.yudao.module.srm.dal.mysql.naslocator.SrmNasLocatorRefreshTaskMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.FILE_NAS_READ_FAILED;
import static cn.iocoder.yudao.module.srm.enums.ErrorCodeConstants.NAS_LOCATOR_ENTRY_NOT_EXISTS;
import static cn.iocoder.yudao.module.srm.enums.ErrorCodeConstants.NAS_LOCATOR_ENTRY_NOT_FILE;
import static cn.iocoder.yudao.module.srm.enums.ErrorCodeConstants.NAS_LOCATOR_NO_SUCCESS_SNAPSHOT;
import static cn.iocoder.yudao.module.srm.enums.ErrorCodeConstants.NAS_LOCATOR_REFRESH_RUNNING;
import static cn.iocoder.yudao.module.srm.enums.ErrorCodeConstants.NAS_LOCATOR_REFRESH_TASK_NOT_EXISTS;
import static cn.iocoder.yudao.module.srm.enums.ErrorCodeConstants.NAS_LOCATOR_SHARE_CONFIG_INVALID;

@Service
@Validated
@Slf4j
public class SrmNasLocatorServiceImpl implements SrmNasLocatorService {

    static final String STATUS_IDLE = "IDLE";
    static final String STATUS_RUNNING = "RUNNING";
    static final String STATUS_SUCCESS = "SUCCESS";
    static final String STATUS_FAILED = "FAILED";
    static final String ENTRY_TYPE_FILE = "FILE";
    static final String ENTRY_TYPE_DIRECTORY = "DIRECTORY";
    static final String PROTECTED_SERVER = "172.30.30.4";
    static final String PROTECTED_SHARE = "质量体系文件";
    static final String PROTECTED_SCOPE_SHARE = "\\\\" + PROTECTED_SERVER + "\\" + PROTECTED_SHARE;
    static final String ROOT_PATH = "";

    @Resource
    private SrmNasLocatorRefreshTaskMapper refreshTaskMapper;
    @Resource
    private SrmNasLocatorEntryMapper entryMapper;
    @Resource
    private NasBrowserService nasBrowserService;
    @Resource
    private NasSettingsService nasSettingsService;
    private final TransactionTemplate transactionTemplate;

    public SrmNasLocatorServiceImpl(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public SrmNasLocatorStatusRespVO getStatus() {
        Long tenantId = getRequiredTenantId();
        SrmNasLocatorRefreshTaskDO latestTask = refreshTaskMapper.selectLatestTask(tenantId);
        SrmNasLocatorRefreshTaskDO successTask = refreshTaskMapper.selectLatestSuccessTask(tenantId);

        SrmNasLocatorStatusRespVO respVO = new SrmNasLocatorStatusRespVO();
        respVO.setScopeShare(PROTECTED_SCOPE_SHARE);
        respVO.setRootPath(ROOT_PATH);
        respVO.setLatestTaskStatus(latestTask == null ? STATUS_IDLE : latestTask.getStatus());
        if (successTask != null) {
            respVO.setLatestSuccessTime(successTask.getFinishedTime() == null
                    ? null
                    : successTask.getFinishedTime().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            respVO.setFileCount(successTask.getFileCount());
            respVO.setDirectoryCount(successTask.getDirectoryCount());
        } else {
            respVO.setFileCount(0L);
            respVO.setDirectoryCount(0L);
        }
        if (latestTask == null) {
            respVO.setMessage("请先刷新 NAS 索引");
        } else if (STATUS_FAILED.equals(latestTask.getStatus())) {
            respVO.setMessage(StrUtil.blankToDefault(latestTask.getErrorMessage(), "最近一次刷新失败"));
        } else if (STATUS_RUNNING.equals(latestTask.getStatus())) {
            respVO.setMessage("NAS 索引刷新进行中");
        } else {
            respVO.setMessage("最近一次刷新成功");
        }
        return respVO;
    }

    @Override
    public PageResult<SrmNasLocatorFileRespVO> getFilePage(SrmNasLocatorPageReqVO pageReqVO) {
        SrmNasLocatorRefreshTaskDO successTask = requireLatestSuccessTask();
        PageResult<SrmNasLocatorEntryDO> pageResult = entryMapper.selectFilePage(successTask.getId(), pageReqVO);
        List<SrmNasLocatorFileRespVO> list = pageResult.getList().stream()
                .map(this::buildFileResp)
                .toList();
        return new PageResult<>(list, pageResult.getTotal());
    }

    @Override
    public void triggerRefresh() {
        verifyProtectedConfig(nasSettingsService.getRequiredNasConfig());
        Long tenantId = getRequiredTenantId();
        if (refreshTaskMapper.selectRunningTask(tenantId) != null) {
            throw exception(NAS_LOCATOR_REFRESH_RUNNING);
        }
        SrmNasLocatorRefreshTaskDO task = SrmNasLocatorRefreshTaskDO.builder()
                .status(STATUS_RUNNING)
                .scopeShare(PROTECTED_SCOPE_SHARE)
                .rootPath(ROOT_PATH)
                .startedTime(LocalDateTime.now())
                .directoryCount(0L)
                .fileCount(0L)
                .build();
        task.setTenantId(tenantId);
        refreshTaskMapper.insert(task);
        CompletableFuture.runAsync(() -> TenantUtils.execute(tenantId, () -> executeRefreshSafely(task.getId())));
    }

    @Override
    public void download(Long id, HttpServletResponse response) throws Exception {
        SrmNasLocatorEntryDO entry = entryMapper.selectById(id);
        if (entry == null || !Objects.equals(entry.getTenantId(), getRequiredTenantId())) {
            throw exception(NAS_LOCATOR_ENTRY_NOT_EXISTS);
        }
        if (!ENTRY_TYPE_FILE.equals(entry.getEntryType())) {
            throw exception(NAS_LOCATOR_ENTRY_NOT_FILE);
        }
        SrmNasLocatorRefreshTaskDO task = refreshTaskMapper.selectById(entry.getRefreshTaskId());
        if (task == null
                || !Objects.equals(task.getTenantId(), getRequiredTenantId())
                || !STATUS_SUCCESS.equals(task.getStatus())) {
            throw exception(NAS_LOCATOR_ENTRY_NOT_EXISTS);
        }
        verifyProtectedConfig(nasSettingsService.getRequiredNasConfig());
        String fileName = entry.getName();
        response.setContentType(StrUtil.blankToDefault(FileTypeUtils.getMineType(fileName), "application/octet-stream"));
        response.setHeader("Content-Disposition", ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build()
                .toString());
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition");
        if (entry.getSize() != null && entry.getSize() >= 0) {
            response.setContentLengthLong(entry.getSize());
        }
        nasBrowserService.writeFileTo(entry.getPath(), response.getOutputStream());
    }

    void runRefreshNow(Long taskId) {
        executeRefreshSafely(taskId);
    }

    private void executeRefreshSafely(Long taskId) {
        try {
            executeRefresh(taskId);
        } catch (RuntimeException exception) {
            log.error("[executeRefreshSafely][taskId({}) SRM NAS locator refresh failed]", taskId, exception);
            markTaskFailed(taskId, exception.getMessage());
        }
    }

    private void executeRefresh(Long taskId) {
        SrmNasLocatorRefreshTaskDO task = requireRunningTask(taskId);
        NasConnectionConfig config = nasSettingsService.getRequiredNasConfig();
        verifyProtectedConfig(config);
        RefreshSnapshot snapshot = nasBrowserService.executeInSession(config, this::loadSnapshot);
        persistSuccessSnapshot(task, snapshot);
        cleanupOldSnapshots(task.getTenantId());
    }

    private RefreshSnapshot loadSnapshot(NasBrowserService.NasSessionScope nasSessionScope) {
        long directoryCount = 0L;
        long fileCount = 0L;
        List<SrmNasLocatorEntryDO> entries = new ArrayList<>();
        Deque<QueuedDirectory> queue = new ArrayDeque<>();
        queue.add(QueuedDirectory.rootDirectory());
        while (!queue.isEmpty()) {
            QueuedDirectory currentDirectory = queue.removeFirst();
            FileNasListRespVO response;
            try {
                response = nasSessionScope.listFiles(currentDirectory.path());
            } catch (RuntimeException exception) {
                if (shouldSkipUnreadableDirectory(currentDirectory, exception)) {
                    log.warn("[loadSnapshot][skip unreadable directory({}) because {}]",
                            currentDirectory.path(), StrUtil.blankToDefault(exception.getMessage(), exception.getClass().getSimpleName()));
                    continue;
                }
                throw exception;
            }
            if (!currentDirectory.root()) {
                FileNasListRespVO.Item currentItem = currentDirectory.item();
                String parentPath = resolveParentPath(currentItem.getPath());
                directoryCount++;
                entries.add(SrmNasLocatorEntryDO.builder()
                        .entryType(ENTRY_TYPE_DIRECTORY)
                        .name(currentItem.getName())
                        .path(currentItem.getPath())
                        .pathHash(DigestUtil.sha256Hex(currentItem.getPath()))
                        .parentPath(parentPath)
                        .size(0L)
                        .modifiedAt(currentItem.getModifiedAt())
                        .build());
            }
            List<FileNasListRespVO.Item> items = response.getItems().stream()
                    .sorted(Comparator.comparing(FileNasListRespVO.Item::getName, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            for (FileNasListRespVO.Item item : items) {
                if (shouldSkipFromSnapshot(item)) {
                    continue;
                }
                String parentPath = resolveParentPath(item.getPath());
                if (Boolean.TRUE.equals(item.getDir())) {
                    queue.addLast(QueuedDirectory.fromItem(item));
                } else {
                    fileCount++;
                    entries.add(SrmNasLocatorEntryDO.builder()
                            .entryType(ENTRY_TYPE_FILE)
                            .name(item.getName())
                            .path(item.getPath())
                            .pathHash(DigestUtil.sha256Hex(item.getPath()))
                            .parentPath(parentPath)
                            .size(item.getSize())
                            .modifiedAt(item.getModifiedAt())
                            .build());
                }
            }
        }
        return new RefreshSnapshot(entries, directoryCount, fileCount);
    }

    protected void persistSuccessSnapshot(SrmNasLocatorRefreshTaskDO task, RefreshSnapshot snapshot) {
        transactionTemplate.executeWithoutResult(status -> {
            for (SrmNasLocatorEntryDO entry : snapshot.entries()) {
                entry.setTenantId(task.getTenantId());
                entry.setRefreshTaskId(task.getId());
            }
            entryMapper.insertBatch(snapshot.entries());
            task.setStatus(STATUS_SUCCESS);
            task.setFinishedTime(LocalDateTime.now());
            task.setDirectoryCount(snapshot.directoryCount());
            task.setFileCount(snapshot.fileCount());
            task.setErrorMessage(null);
            refreshTaskMapper.updateById(task);
        });
    }

    protected void markTaskFailed(Long taskId, String message) {
        transactionTemplate.executeWithoutResult(status -> {
            SrmNasLocatorRefreshTaskDO task = refreshTaskMapper.selectById(taskId);
            if (task == null) {
                return;
            }
            task.setStatus(STATUS_FAILED);
            task.setFinishedTime(LocalDateTime.now());
            task.setErrorMessage(StrUtil.blankToDefault(message, "NAS 索引刷新失败"));
            refreshTaskMapper.updateById(task);
        });
    }

    protected void cleanupOldSnapshots(Long tenantId) {
        transactionTemplate.executeWithoutResult(status -> {
            for (SrmNasLocatorRefreshTaskDO failedTask : refreshTaskMapper.selectFailedTasks(tenantId)) {
                deleteSnapshot(failedTask.getId());
                refreshTaskMapper.deleteById(failedTask.getId());
            }
            List<SrmNasLocatorRefreshTaskDO> successTasks = refreshTaskMapper.selectSuccessTasksDesc(tenantId);
            for (int i = 2; i < successTasks.size(); i++) {
                SrmNasLocatorRefreshTaskDO staleTask = successTasks.get(i);
                deleteSnapshot(staleTask.getId());
                refreshTaskMapper.deleteById(staleTask.getId());
            }
        });
    }

    private void deleteSnapshot(Long refreshTaskId) {
        entryMapper.deleteByRefreshTaskId(refreshTaskId);
    }

    private SrmNasLocatorRefreshTaskDO requireLatestSuccessTask() {
        SrmNasLocatorRefreshTaskDO successTask = refreshTaskMapper.selectLatestSuccessTask(getRequiredTenantId());
        if (successTask == null) {
            throw exception(NAS_LOCATOR_NO_SUCCESS_SNAPSHOT);
        }
        return successTask;
    }

    private SrmNasLocatorRefreshTaskDO requireRunningTask(Long taskId) {
        SrmNasLocatorRefreshTaskDO task = refreshTaskMapper.selectById(taskId);
        if (task == null
                || !Objects.equals(task.getTenantId(), getRequiredTenantId())
                || !STATUS_RUNNING.equals(task.getStatus())) {
            throw exception(NAS_LOCATOR_REFRESH_TASK_NOT_EXISTS);
        }
        return task;
    }

    private void verifyProtectedConfig(NasConnectionConfig config) {
        if (config == null
                || !PROTECTED_SERVER.equals(StrUtil.trim(config.server()))
                || !PROTECTED_SHARE.equals(StrUtil.trim(config.share()))) {
            throw exception(NAS_LOCATOR_SHARE_CONFIG_INVALID);
        }
    }

    private Long getRequiredTenantId() {
        return TenantContextHolder.getRequiredTenantId();
    }

    private String resolveParentPath(String path) {
        if (StrUtil.isBlank(path) || !path.contains("/")) {
            return "";
        }
        return path.substring(0, path.lastIndexOf('/'));
    }

    private boolean shouldSkipFromSnapshot(FileNasListRespVO.Item item) {
        return Boolean.TRUE.equals(item.getDir())
                && (Boolean.TRUE.equals(item.getSystem()) || Boolean.TRUE.equals(item.getHidden()));
    }

    private boolean shouldSkipUnreadableDirectory(QueuedDirectory directory, RuntimeException exception) {
        return !directory.root() && isAccessDeniedReadFailure(exception);
    }

    private boolean isAccessDeniedReadFailure(RuntimeException exception) {
        if (!(exception instanceof ServiceException serviceException)
                || !Objects.equals(serviceException.getCode(), FILE_NAS_READ_FAILED.getCode())) {
            return false;
        }
        String message = StrUtil.nullToEmpty(serviceException.getMessage()).toLowerCase();
        return message.contains("access denied")
                || message.contains("status_access_denied")
                || message.contains("拒绝访问");
    }

    private SrmNasLocatorFileRespVO buildFileResp(SrmNasLocatorEntryDO entry) {
        SrmNasLocatorFileRespVO respVO = new SrmNasLocatorFileRespVO();
        respVO.setId(entry.getId());
        respVO.setFileName(entry.getName());
        respVO.setDirectoryPath(entry.getParentPath());
        respVO.setFullPath(entry.getPath());
        respVO.setSize(entry.getSize());
        respVO.setModifiedAt(entry.getModifiedAt());
        return respVO;
    }

    private record RefreshSnapshot(List<SrmNasLocatorEntryDO> entries, long directoryCount, long fileCount) {
    }

    private record QueuedDirectory(FileNasListRespVO.Item item, String path, boolean root) {

        private static QueuedDirectory rootDirectory() {
            return new QueuedDirectory(null, ROOT_PATH, true);
        }

        private static QueuedDirectory fromItem(FileNasListRespVO.Item item) {
            return new QueuedDirectory(item, item.getPath(), false);
        }
    }
}
