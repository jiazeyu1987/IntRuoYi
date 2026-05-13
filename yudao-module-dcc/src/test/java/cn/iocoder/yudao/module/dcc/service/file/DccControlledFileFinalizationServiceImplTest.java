package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileAccessLogDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileStampDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileAccessLogMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileStampMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessSubjectTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
import cn.iocoder.yudao.module.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ACCESS_DENIED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_STAMP_RETRY_NOT_ALLOWED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileFinalizationServiceImplTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private DccControlledFileStampMapper stampMapper;
    @Mock
    private DccControlledFileAccessLogMapper accessLogMapper;
    @Mock
    private DccDirectoryAccessRuleMapper accessRuleMapper;
    @Mock
    private FileMapper fileMapper;
    @Mock
    private FileService fileService;
    @Mock
    private NotifyMessageSendApi notifyMessageSendApi;
    @Mock
    private AdminUserApi adminUserApi;
    @Mock
    private PermissionApi permissionApi;
    @Mock
    private DccPdfStampService pdfStampService;

    @InjectMocks
    private DccControlledFileFinalizationServiceImpl finalizationService;

    @Test
    void handleProcessInstanceStatusChanged_approve_stampsAndNotifies() throws Exception {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(900L)
                .directoryId(20L)
                .originalFileId(100L)
                .title("SOP-001")
                .versionNo("V1.0")
                .requesterId(99L)
                .status(DccControlledFileStatusEnum.APPROVING.getStatus())
                .build();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);
        when(fileMapper.selectById(100L)).thenReturn(FileDO.builder()
                .id(100L).configId(1L).path("dcc/source.pdf").name("source.pdf").url("http://origin").type("application/pdf").size(100L).build());
        when(fileService.getFileContent(1L, "dcc/source.pdf")).thenReturn("pdf".getBytes());
        when(pdfStampService.stamp(any(), eq("CONTROLLED COPY"))).thenReturn("stamped".getBytes());
        when(fileService.createFile("stamped".getBytes(), "source_controlled.pdf", "dcc/stamped", "application/pdf")).thenReturn("http://stamped");
        when(fileMapper.selectFirstOne(any(), eq("http://stamped"))).thenReturn(FileDO.builder().id(200L).url("http://stamped").build());
        when(notifyMessageSendApi.sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class))).thenReturn(1L);

        BpmProcessInstanceStatusEvent event = new BpmProcessInstanceStatusEvent(this);
        event.setProcessDefinitionKey(DccControlledFileWorkflowServiceImpl.BPM_PROCESS_DEFINITION_KEY);
        event.setBusinessKey("900");
        event.setStatus(BpmProcessInstanceStatusEnum.APPROVE.getStatus());

        finalizationService.handleProcessInstanceStatusChanged(event);

        ArgumentCaptor<DccControlledFileDO> updateCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper, org.mockito.Mockito.atLeastOnce()).updateById(updateCaptor.capture());
        assertTrue(updateCaptor.getAllValues().stream().anyMatch(item ->
                DccControlledFileStatusEnum.STAMPED.getStatus().equals(item.getStatus()) && Long.valueOf(200L).equals(item.getStampedFileId())));
        verify(stampMapper, org.mockito.Mockito.atLeastOnce()).insert(any(DccControlledFileStampDO.class));
        verify(notifyMessageSendApi).sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class));
    }

    @Test
    void handleProcessInstanceStatusChanged_reject_updatesStatusAndNotifies() {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(900L)
                .requesterId(99L)
                .title("SOP-001")
                .versionNo("V1.0")
                .status(DccControlledFileStatusEnum.APPROVING.getStatus())
                .build();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);
        when(notifyMessageSendApi.sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class))).thenReturn(1L);

        BpmProcessInstanceStatusEvent event = new BpmProcessInstanceStatusEvent(this);
        event.setProcessDefinitionKey(DccControlledFileWorkflowServiceImpl.BPM_PROCESS_DEFINITION_KEY);
        event.setBusinessKey("900");
        event.setStatus(BpmProcessInstanceStatusEnum.REJECT.getStatus());
        event.setReason("驳回");

        finalizationService.handleProcessInstanceStatusChanged(event);

        ArgumentCaptor<DccControlledFileDO> updateCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper).updateById(updateCaptor.capture());
        assertEquals(DccControlledFileStatusEnum.REJECTED.getStatus(), updateCaptor.getValue().getStatus());
        verify(notifyMessageSendApi).sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class));
    }

    @Test
    void previewControlledFile_accessDenied_logsAndThrows() {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(900L)
                .directoryId(20L)
                .stampedFileId(200L)
                .status(DccControlledFileStatusEnum.STAMPED.getStatus())
                .build();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);
        doReturn(List.of()).when(accessRuleMapper).selectListByDirectoryId(20L);
        when(adminUserApi.getUser(99L)).thenReturn(new AdminUserRespDTO().setId(99L).setDeptId(10L).setPostIds(Set.of()));

        assertServiceException(() -> finalizationService.readPreviewFile(99L, 900L), CONTROLLED_FILE_ACCESS_DENIED);
        verify(accessLogMapper).insert(any(DccControlledFileAccessLogDO.class));
    }

    @Test
    void downloadControlledFile_allowed_readsStampedFileAndLogs() throws Exception {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(900L)
                .directoryId(20L)
                .stampedFileId(200L)
                .status(DccControlledFileStatusEnum.STAMPED.getStatus())
                .build();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);
        doReturn(List.of(
                DccDirectoryAccessRuleDO.builder()
                        .id(1L)
                        .directoryId(20L)
                        .subjectType(String.valueOf(DccAccessSubjectTypeEnum.USER.getType()))
                        .subjectId(99L)
                        .canQuery(true)
                        .canPreview(true)
                        .canDownload(true)
                        .active(true)
                        .build()
        )).when(accessRuleMapper).selectListByDirectoryId(20L);
        when(adminUserApi.getUser(99L)).thenReturn(new AdminUserRespDTO().setId(99L).setDeptId(10L).setPostIds(Set.of()));
        when(fileMapper.selectById(200L)).thenReturn(FileDO.builder()
                .id(200L).configId(1L).path("dcc/stamped.pdf").name("stamped.pdf").type("application/pdf").size(100L).build());
        when(fileService.getFileContent(1L, "dcc/stamped.pdf")).thenReturn("pdf".getBytes());

        DccControlledFileBinary binary = finalizationService.readDownloadFile(99L, 900L);

        assertEquals("stamped.pdf", binary.fileName());
        assertEquals("application/pdf", binary.contentType());
        assertEquals("pdf", new String(binary.bytes()));
        verify(accessLogMapper).insert(any(DccControlledFileAccessLogDO.class));
    }

    @Test
    void retryStamp_success_restampsAndNotifies() throws Exception {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(901L)
                .directoryId(20L)
                .originalFileId(101L)
                .title("SOP-FAILED")
                .versionNo("V1.1")
                .requesterId(99L)
                .status(DccControlledFileStatusEnum.STAMP_FAILED.getStatus())
                .build();
        when(controlledFileMapper.selectById(901L)).thenReturn(file);
        when(fileMapper.selectById(101L)).thenReturn(FileDO.builder()
                .id(101L).configId(1L).path("dcc/source-failed.pdf").name("source-failed.pdf").url("http://origin").type("application/pdf").size(100L).build());
        when(fileService.getFileContent(1L, "dcc/source-failed.pdf")).thenReturn("pdf".getBytes());
        when(pdfStampService.stamp(any(), eq("CONTROLLED COPY"))).thenReturn("stamped".getBytes());
        when(fileService.createFile("stamped".getBytes(), "source-failed_controlled.pdf", "dcc/stamped", "application/pdf")).thenReturn("http://stamped-retry");
        when(fileMapper.selectFirstOne(any(), eq("http://stamped-retry"))).thenReturn(FileDO.builder().id(201L).url("http://stamped-retry").build());
        when(notifyMessageSendApi.sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class))).thenReturn(1L);

        finalizationService.retryStamp(901L);

        ArgumentCaptor<DccControlledFileDO> updateCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper, org.mockito.Mockito.atLeastOnce()).updateById(updateCaptor.capture());
        assertTrue(updateCaptor.getAllValues().stream().anyMatch(item ->
                DccControlledFileStatusEnum.STAMPING.getStatus().equals(item.getStatus())));
        assertTrue(updateCaptor.getAllValues().stream().anyMatch(item ->
                DccControlledFileStatusEnum.STAMPED.getStatus().equals(item.getStatus()) && Long.valueOf(201L).equals(item.getStampedFileId())));
        verify(stampMapper, org.mockito.Mockito.atLeastOnce()).insert(any(DccControlledFileStampDO.class));
        verify(notifyMessageSendApi).sendSingleMessageToAdmin(any(NotifySendSingleToUserReqDTO.class));
    }

    @Test
    void retryStamp_invalidStatus_throws() {
        when(controlledFileMapper.selectById(902L)).thenReturn(DccControlledFileDO.builder()
                .id(902L)
                .status(DccControlledFileStatusEnum.APPROVING.getStatus())
                .build());

        assertServiceException(() -> finalizationService.retryStamp(902L), CONTROLLED_FILE_STAMP_RETRY_NOT_ALLOWED);
    }
}
