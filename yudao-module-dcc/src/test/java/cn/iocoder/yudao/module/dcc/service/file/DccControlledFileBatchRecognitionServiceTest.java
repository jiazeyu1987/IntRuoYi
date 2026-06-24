package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileProjectCodeRecognitionRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileBatchRecognitionCreateReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileBatchRecognitionTaskRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileBatchRecognitionTaskDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileBatchRecognitionTaskMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileBatchRecognitionServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileBatchRecognitionTaskMapper taskMapper;
    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private DccFileDirectoryMapper directoryMapper;
    @Mock
    private DccControlledFileQueryService queryService;
    @Mock
    private DccControlledFileProjectCodeRecognitionService projectCodeRecognitionService;
    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private DccControlledFileBatchRecognitionServiceImpl service;

    @Test
    void createTaskReturnsActiveTaskWhenExistingTaskRunning() {
        DccControlledFileBatchRecognitionTaskDO existing = task(100L);
        existing.setStatus(DccControlledFileBatchRecognitionServiceImpl.TASK_STATUS_RUNNING);
        when(taskMapper.selectActiveTask()).thenReturn(existing);

        DccControlledFileBatchRecognitionTaskRespVO respVO = service.createTask(99L, createReq());

        assertEquals(100L, respVO.getTaskId());
        verify(queryService, never()).listControlledFileBrowserCandidates(any(), any());
    }

    @Test
    void createTaskPersistsCurrentScopeSnapshotAndZeroCandidateCounts() {
        List<DccFileDirectoryDO> directories = List.of(
                DccFileDirectoryDO.builder().id(1L).name("QMS documents").build(),
                DccFileDirectoryDO.builder().id(2L).parentId(1L).name("3-1 RE 可编辑").build()
        );
        when(taskMapper.selectActiveTask()).thenReturn(null);
        when(directoryMapper.selectList()).thenReturn(directories);
        when(queryService.listControlledFileBrowserCandidates(eq(99L), any(DccControlledFilePageReqVO.class)))
                .thenReturn(List.of());
        final DccControlledFileBatchRecognitionTaskDO[] holder = new DccControlledFileBatchRecognitionTaskDO[1];
        doAnswer(invocation -> {
            DccControlledFileBatchRecognitionTaskDO task = invocation.getArgument(0);
            task.setId(200L);
            holder[0] = cloneTask(task);
            return 1;
        }).when(taskMapper).insert(any(DccControlledFileBatchRecognitionTaskDO.class));
        when(taskMapper.selectById(200L)).thenAnswer(invocation -> holder[0]);

        DccControlledFileBatchRecognitionTaskRespVO respVO = service.createTask(99L, createReq());

        assertEquals(200L, respVO.getTaskId());
        assertEquals("CURRENT", respVO.getScope());
        assertEquals(2L, respVO.getDirectoryId());
        assertEquals("QMS documents/3-1 RE 可编辑", respVO.getDirectoryPath());
        assertEquals(0L, respVO.getTotalCount());
        assertEquals("COMPLETED", respVO.getStatus());
        ArgumentCaptor<DccControlledFilePageReqVO> pageReqCaptor = ArgumentCaptor.forClass(DccControlledFilePageReqVO.class);
        verify(queryService).listControlledFileBrowserCandidates(eq(99L), pageReqCaptor.capture());
        assertEquals(2L, pageReqCaptor.getValue().getDirectoryId());
        assertEquals(true, pageReqCaptor.getValue().getIncludeDescendantDirectories());
        assertEquals(true, pageReqCaptor.getValue().getLatestVersionOnly());
    }

    @Test
    void processWaitingTasksSkipsExistingValuesWhenOverwriteDisabled() {
        DccControlledFileBatchRecognitionTaskDO task = task(300L);
        task.setCandidateIdsJson("[900]");
        task.setTotalCount(1L);
        task.setRemainingCount(1L);
        task.setOverwriteExisting(false);
        final DccControlledFileBatchRecognitionTaskDO[] holder = { cloneTask(task) };
        when(taskMapper.selectWaitingTasks()).thenReturn(List.of(holder[0]));
        when(taskMapper.selectById(300L)).thenAnswer(invocation -> holder[0]);
        when(taskMapper.claimWaitingTask(eq(300L), any())).thenAnswer(invocation -> {
            holder[0].setStatus("RUNNING");
            holder[0].setStartedAt(java.time.LocalDateTime.now());
            return 1;
        });
        doAnswer(invocation -> {
            DccControlledFileBatchRecognitionTaskDO update = invocation.getArgument(0);
            applyTaskUpdate(holder[0], update);
            return 1;
        }).when(taskMapper).updateById(any(DccControlledFileBatchRecognitionTaskDO.class));
        when(controlledFileMapper.selectById(900L)).thenReturn(DccControlledFileDO.builder()
                .id(900L)
                .productCode("CODE-EXIST")
                .build());

        service.processWaitingTasks();

        assertEquals("COMPLETED", holder[0].getStatus());
        assertEquals(1L, holder[0].getProcessedCount());
        assertEquals(0L, holder[0].getSuccessCount());
        assertEquals(0L, holder[0].getFailedCount());
        assertEquals(1L, holder[0].getSkippedExistingCount());
        verify(projectCodeRecognitionService, never()).recognizeProjectCode(any(), any());
    }

    @Test
    void processWaitingTasksCountsSuccessAndFailure() {
        DccControlledFileBatchRecognitionTaskDO task = task(301L);
        task.setCandidateIdsJson("[901,902]");
        task.setTotalCount(2L);
        task.setRemainingCount(2L);
        task.setOverwriteExisting(true);
        final DccControlledFileBatchRecognitionTaskDO[] holder = { cloneTask(task) };
        when(taskMapper.selectWaitingTasks()).thenReturn(List.of(holder[0]));
        when(taskMapper.selectById(301L)).thenAnswer(invocation -> holder[0]);
        when(taskMapper.claimWaitingTask(eq(301L), any())).thenAnswer(invocation -> {
            holder[0].setStatus("RUNNING");
            holder[0].setStartedAt(java.time.LocalDateTime.now());
            return 1;
        });
        doAnswer(invocation -> {
            DccControlledFileBatchRecognitionTaskDO update = invocation.getArgument(0);
            applyTaskUpdate(holder[0], update);
            return 1;
        }).when(taskMapper).updateById(any(DccControlledFileBatchRecognitionTaskDO.class));
        when(controlledFileMapper.selectById(901L)).thenReturn(DccControlledFileDO.builder().id(901L).build());
        when(controlledFileMapper.selectById(902L)).thenReturn(DccControlledFileDO.builder().id(902L).build());
        when(projectCodeRecognitionService.recognizeProjectCode(99L, 901L))
                .thenReturn(new DccControlledFileProjectCodeRecognitionRespVO());
        when(projectCodeRecognitionService.recognizeProjectCode(99L, 902L))
                .thenThrow(new IllegalStateException("no match"));
        holder[0].setOperatorUserId(99L);

        service.processWaitingTasks();

        assertEquals("COMPLETED", holder[0].getStatus());
        assertEquals(2L, holder[0].getProcessedCount());
        assertEquals(1L, holder[0].getSuccessCount());
        assertEquals(1L, holder[0].getFailedCount());
        assertEquals(0L, holder[0].getSkippedExistingCount());
        assertEquals(0L, holder[0].getRemainingCount());
        assertEquals("no match", holder[0].getLastFailureMessage());
    }

    @Test
    void processWaitingTasksTruncatesLongFailureMessageBeforePersistingProgress() {
        DccControlledFileBatchRecognitionTaskDO task = task(302L);
        task.setCandidateIdsJson("[903]");
        task.setTotalCount(1L);
        task.setRemainingCount(1L);
        task.setOverwriteExisting(true);
        final DccControlledFileBatchRecognitionTaskDO[] holder = { cloneTask(task) };
        when(taskMapper.selectWaitingTasks()).thenReturn(List.of(holder[0]));
        when(taskMapper.selectById(302L)).thenAnswer(invocation -> holder[0]);
        when(taskMapper.claimWaitingTask(eq(302L), any())).thenAnswer(invocation -> {
            holder[0].setStatus("RUNNING");
            holder[0].setStartedAt(java.time.LocalDateTime.now());
            return 1;
        });
        doAnswer(invocation -> {
            DccControlledFileBatchRecognitionTaskDO update = invocation.getArgument(0);
            String failureMessage = update.getLastFailureMessage();
            if (failureMessage != null && failureMessage.length() > 512) {
                throw new IllegalStateException("Data truncation: Data too long for column 'last_failure_message' at row 1");
            }
            applyTaskUpdate(holder[0], update);
            return 1;
        }).when(taskMapper).updateById(any(DccControlledFileBatchRecognitionTaskDO.class));
        when(controlledFileMapper.selectById(903L)).thenReturn(DccControlledFileDO.builder().id(903L).build());
        holder[0].setOperatorUserId(99L);
        when(projectCodeRecognitionService.recognizeProjectCode(99L, 903L))
                .thenThrow(new IllegalStateException("x".repeat(600)));

        service.processWaitingTasks();

        assertEquals("COMPLETED", holder[0].getStatus());
        assertEquals(1L, holder[0].getProcessedCount());
        assertEquals(0L, holder[0].getSuccessCount());
        assertEquals(1L, holder[0].getFailedCount());
        assertEquals(0L, holder[0].getRemainingCount());
        assertTrue(holder[0].getLastFailureMessage().length() <= 512);
    }

    private DccControlledFileBatchRecognitionCreateReqVO createReq() {
        DccControlledFileBatchRecognitionCreateReqVO reqVO = new DccControlledFileBatchRecognitionCreateReqVO();
        reqVO.setScope("CURRENT");
        reqVO.setDirectoryId(2L);
        reqVO.setIncludeDescendantDirectories(true);
        reqVO.setOverwriteExisting(false);
        reqVO.setSyncFileNameTitle(true);
        return reqVO;
    }

    private DccControlledFileBatchRecognitionTaskDO task(Long id) {
        return DccControlledFileBatchRecognitionTaskDO.builder()
                .id(id)
                .operatorUserId(99L)
                .scopeType("CURRENT")
                .directoryId(2L)
                .directoryPathSnapshot("QMS documents/3-1 RE 可编辑")
                .overwriteExisting(false)
                .syncFileNameTitle(true)
                .status("WAITING")
                .totalCount(0L)
                .processedCount(0L)
                .successCount(0L)
                .failedCount(0L)
                .skippedExistingCount(0L)
                .remainingCount(0L)
                .candidateIdsJson("[]")
                .build();
    }

    private DccControlledFileBatchRecognitionTaskDO cloneTask(DccControlledFileBatchRecognitionTaskDO task) {
        return DccControlledFileBatchRecognitionTaskDO.builder()
                .id(task.getId())
                .operatorUserId(task.getOperatorUserId())
                .scopeType(task.getScopeType())
                .directoryId(task.getDirectoryId())
                .directoryPathSnapshot(task.getDirectoryPathSnapshot())
                .keyword(task.getKeyword())
                .statusFilter(task.getStatusFilter())
                .categoryId(task.getCategoryId())
                .overwriteExisting(task.getOverwriteExisting())
                .syncFileNameTitle(task.getSyncFileNameTitle())
                .candidateIdsJson(task.getCandidateIdsJson())
                .status(task.getStatus())
                .totalCount(task.getTotalCount())
                .processedCount(task.getProcessedCount())
                .successCount(task.getSuccessCount())
                .failedCount(task.getFailedCount())
                .skippedExistingCount(task.getSkippedExistingCount())
                .remainingCount(task.getRemainingCount())
                .lastFailureMessage(task.getLastFailureMessage())
                .startedAt(task.getStartedAt())
                .completedAt(task.getCompletedAt())
                .build();
    }

    private void applyTaskUpdate(DccControlledFileBatchRecognitionTaskDO target, DccControlledFileBatchRecognitionTaskDO update) {
        if (update.getStatus() != null) target.setStatus(update.getStatus());
        if (update.getProcessedCount() != null) target.setProcessedCount(update.getProcessedCount());
        if (update.getSuccessCount() != null) target.setSuccessCount(update.getSuccessCount());
        if (update.getFailedCount() != null) target.setFailedCount(update.getFailedCount());
        if (update.getSkippedExistingCount() != null) target.setSkippedExistingCount(update.getSkippedExistingCount());
        if (update.getRemainingCount() != null) target.setRemainingCount(update.getRemainingCount());
        if (update.getLastFailureMessage() != null || target.getLastFailureMessage() == null) {
            target.setLastFailureMessage(update.getLastFailureMessage());
        }
        if (update.getStartedAt() != null) target.setStartedAt(update.getStartedAt());
        if (update.getCompletedAt() != null) target.setCompletedAt(update.getCompletedAt());
    }
}
