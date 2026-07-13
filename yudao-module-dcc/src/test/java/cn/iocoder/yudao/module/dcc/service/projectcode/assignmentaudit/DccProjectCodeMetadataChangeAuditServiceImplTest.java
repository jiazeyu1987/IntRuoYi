package cn.iocoder.yudao.module.dcc.service.projectcode.assignmentaudit;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMetadataChangeDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMetadataChangeItemDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMetadataChangeItemMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMetadataChangeMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeMapper;
import cn.iocoder.yudao.module.dcc.service.projectcode.assignment.DccProjectCodeAssignmentAuthorization;
import cn.iocoder.yudao.module.dcc.service.projectcode.assignment.DccProjectCodeAssignmentService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccProjectCodeMetadataChangeAuditServiceImplTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileMetadataChangeMapper changeMapper;
    @Mock
    private DccControlledFileMetadataChangeItemMapper changeItemMapper;
    @Mock
    private DccProjectCodeAssignmentMapper assignmentMapper;
    @Mock
    private DccProjectCodeMapper projectCodeMapper;
    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private AdminUserApi adminUserApi;
    @Mock
    private DccProjectCodeAssignmentService assignmentService;

    @InjectMocks
    private DccProjectCodeMetadataChangeAuditServiceImpl auditService;

    @Test
    void recordMetadataChange_allowsUnchangedNullFieldsAndWritesChangedItems() {
        DccControlledFileDO beforeFile = baseFile().fileTypeLevel2(null).build();
        DccControlledFileDO afterFile = baseFile().fileTypeLevel2("DMR").build();
        doAnswer(invocation -> {
            DccControlledFileMetadataChangeDO change = invocation.getArgument(0);
            change.setId(7000L);
            return 1;
        }).when(changeMapper).insert(any(DccControlledFileMetadataChangeDO.class));
        when(changeItemMapper.insert(any(DccControlledFileMetadataChangeItemDO.class))).thenReturn(1);

        auditService.recordMetadataChange(new DccProjectCodeMetadataChangeCommand(
                123L,
                DccProjectCodeAssignmentAuthorization.assignedUser(9100L, 3000L),
                beforeFile,
                afterFile,
                "修正 AI 分类"));

        ArgumentCaptor<DccControlledFileMetadataChangeItemDO> itemCaptor =
                ArgumentCaptor.forClass(DccControlledFileMetadataChangeItemDO.class);
        verify(changeItemMapper).insert(itemCaptor.capture());
        assertEquals(7000L, itemCaptor.getValue().getChangeId());
        assertEquals("fileTypeLevel2", itemCaptor.getValue().getFieldName());
        assertEquals("文件类别 II", itemCaptor.getValue().getFieldLabel());
        assertEquals("DMR", itemCaptor.getValue().getNewValueText());
        verify(assignmentService).markAssignmentFileChanged(9100L, 900L, 1);
    }

    private DccControlledFileDO.DccControlledFileDOBuilder baseFile() {
        return DccControlledFileDO.builder()
                .id(900L)
                .masterId(700L)
                .productMasterId(5000L)
                .productCode("PRD20260604001")
                .productName("离心泵")
                .dccProjectCodeId(3000L)
                .needTraining(Boolean.FALSE)
                .fileName("NEW-SOP")
                .fileNumber("DOC-NEW")
                .categoryId(11L)
                .directoryId(31L);
    }
}
