package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileMetadataUpdateReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMasterDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMasterMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_FILE_NUMBER_CONFLICT;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_CODE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SUBMIT_DIRECTORY_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileMetadataUpdateServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccFileCategoryMapper categoryMapper;
    @Mock
    private DccCategoryDirectoryBindingMapper categoryDirectoryBindingMapper;
    @Mock
    private DccFileDirectoryMapper directoryMapper;
    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private DccControlledFileMasterMapper controlledFileMasterMapper;
    @Mock
    private PermissionApi permissionApi;

    @InjectMocks
    private DccControlledFileMetadataUpdateServiceImpl metadataUpdateService;

    @Test
    void updateMetadata_docControlUpdatesFieldsMaintainsMasterAndDoesNotTouchWorkflow() {
        DccControlledFileMetadataUpdateReqVO reqVO = updateReq();
        DccControlledFileDO file = activeFile();
        mockDocControl();
        mockTargetCategoryAndDirectory();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);
        when(controlledFileMasterMapper.selectById(700L)).thenReturn(oldMaster());
        when(controlledFileMapper.selectListByMasterId(700L)).thenReturn(List.of(file));

        metadataUpdateService.updateMetadata(99L, 900L, reqVO);

        ArgumentCaptor<DccControlledFileMasterDO> masterCaptor = ArgumentCaptor.forClass(DccControlledFileMasterDO.class);
        verify(controlledFileMasterMapper).updateById(masterCaptor.capture());
        assertEquals(700L, masterCaptor.getValue().getId());
        assertEquals(11L, masterCaptor.getValue().getCategoryId());
        assertEquals("NEW-SOP", masterCaptor.getValue().getFileName());
        assertEquals("DOC-NEW", masterCaptor.getValue().getFileNumber());
        assertEquals(900L, masterCaptor.getValue().getCurrentActiveControlledFileId());

        ArgumentCaptor<DccControlledFileDO> fileCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper).updateById(fileCaptor.capture());
        assertEquals(900L, fileCaptor.getValue().getId());
        assertEquals(700L, fileCaptor.getValue().getMasterId());
        assertEquals(11L, fileCaptor.getValue().getCategoryId());
        assertEquals(31L, fileCaptor.getValue().getDirectoryId());
        assertEquals("NEW-SOP", fileCaptor.getValue().getFileName());
        assertEquals("NEW-SOP", fileCaptor.getValue().getTitle());
        assertEquals("DOC-NEW", fileCaptor.getValue().getFileNumber());
        assertEquals("PRD20260604001", fileCaptor.getValue().getProductCode());
        assertEquals("离心泵", fileCaptor.getValue().getProductName());
        assertEquals(null, fileCaptor.getValue().getStatus());
        assertEquals(null, fileCaptor.getValue().getProcessInstanceId());
    }

    @Test
    void updateMetadata_superAdminUpdatesFieldsMaintainsMasterAndDoesNotTouchWorkflow() {
        DccControlledFileMetadataUpdateReqVO reqVO = updateReq();
        DccControlledFileDO file = activeFile();
        mockMetadataEditor();
        mockTargetCategoryAndDirectory();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);
        when(controlledFileMasterMapper.selectById(700L)).thenReturn(oldMaster());
        when(controlledFileMapper.selectListByMasterId(700L)).thenReturn(List.of(file));

        metadataUpdateService.updateMetadata(99L, 900L, reqVO);

        ArgumentCaptor<DccControlledFileDO> fileCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper).updateById(fileCaptor.capture());
        assertEquals(900L, fileCaptor.getValue().getId());
        assertEquals("离心泵", fileCaptor.getValue().getProductName());
        assertEquals(null, fileCaptor.getValue().getStatus());
        assertEquals(null, fileCaptor.getValue().getProcessInstanceId());
    }

    @Test
    void updateMetadata_nonDocControlRoleFailsBeforeReadingFile() {
        when(permissionApi.hasAnyRoles(99L, "doc_control", "super_admin"))
                .thenReturn(false);

        assertServiceException(() -> metadataUpdateService.updateMetadata(99L, 900L, updateReq()),
                CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED);

        verify(controlledFileMapper, never()).selectById(900L);
        verify(controlledFileMapper, never()).updateById(any(DccControlledFileDO.class));
    }

    @Test
    void updateMetadata_productCodeMustKeepExistingFourteenAlnumRule() {
        DccControlledFileMetadataUpdateReqVO reqVO = updateReq();
        reqVO.setProductCode("bad-code");
        mockDocControl();

        assertServiceException(() -> metadataUpdateService.updateMetadata(99L, 900L, reqVO),
                CONTROLLED_FILE_PRODUCT_CODE_INVALID);

        verify(controlledFileMapper, never()).selectById(900L);
        verify(controlledFileMapper, never()).updateById(any(DccControlledFileDO.class));
    }

    @Test
    void updateMetadata_directoryMustStayInsideCategoryBindingScope() {
        DccControlledFileMetadataUpdateReqVO reqVO = updateReq();
        reqVO.setDirectoryId(99L);
        mockDocControl();
        when(controlledFileMapper.selectById(900L)).thenReturn(activeFile());
        when(categoryMapper.selectById(11L)).thenReturn(DccFileCategoryDO.builder().id(11L).active(Boolean.TRUE).build());
        when(categoryDirectoryBindingMapper.selectActiveByCategoryId(11L)).thenReturn(
                DccCategoryDirectoryBindingDO.builder().id(1L).categoryId(11L).directoryId(30L).active(Boolean.TRUE).build());
        when(directoryMapper.selectEnabledList()).thenReturn(List.of(
                directory(30L, null),
                directory(31L, 30L),
                directory(99L, null)));

        assertServiceException(() -> metadataUpdateService.updateMetadata(99L, 900L, reqVO),
                CONTROLLED_FILE_SUBMIT_DIRECTORY_INVALID);

        verify(controlledFileMapper, never()).updateById(any(DccControlledFileDO.class));
    }

    @Test
    void updateMetadata_conflictingTargetMasterFailsInsteadOfMergingChains() {
        DccControlledFileMetadataUpdateReqVO reqVO = updateReq();
        mockDocControl();
        mockTargetCategoryAndDirectory();
        when(controlledFileMapper.selectById(900L)).thenReturn(activeFile());
        when(controlledFileMasterMapper.selectById(700L)).thenReturn(oldMaster());
        when(controlledFileMapper.selectListByMasterId(700L)).thenReturn(List.of(activeFile()));
        when(controlledFileMasterMapper.selectByCategoryIdAndFileName(11L, "NEW-SOP")).thenReturn(
                DccControlledFileMasterDO.builder()
                        .id(800L)
                        .categoryId(11L)
                        .fileName("NEW-SOP")
                        .fileNumber("OTHER-NUMBER")
                        .currentActiveControlledFileId(901L)
                        .build());

        assertServiceException(() -> metadataUpdateService.updateMetadata(99L, 900L, reqVO),
                CONTROLLED_FILE_FILE_NUMBER_CONFLICT);

        verify(controlledFileMapper, never()).updateById(any(DccControlledFileDO.class));
    }

    private void mockDocControl() {
        when(permissionApi.hasAnyRoles(99L, "doc_control", "super_admin"))
                .thenReturn(true);
    }

    private void mockMetadataEditor() {
        when(permissionApi.hasAnyRoles(99L, "doc_control", "super_admin"))
                .thenReturn(true);
    }

    private void mockTargetCategoryAndDirectory() {
        when(categoryMapper.selectById(11L)).thenReturn(DccFileCategoryDO.builder().id(11L).active(Boolean.TRUE).build());
        when(categoryDirectoryBindingMapper.selectActiveByCategoryId(11L)).thenReturn(
                DccCategoryDirectoryBindingDO.builder().id(1L).categoryId(11L).directoryId(30L).active(Boolean.TRUE).build());
        when(directoryMapper.selectEnabledList()).thenReturn(List.of(
                directory(30L, null),
                directory(31L, 30L)));
    }

    private DccControlledFileDO activeFile() {
        return DccControlledFileDO.builder()
                .id(900L)
                .masterId(700L)
                .categoryId(10L)
                .directoryId(21L)
                .fileName("OLD-SOP")
                .title("OLD-SOP")
                .fileNumber("DOC-OLD")
                .productCode("PRD20260525001")
                .versionNo("1.0")
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .processInstanceId("proc-1")
                .processDefinitionKey(DccControlledFileWorkflowServiceImpl.BPM_PROCESS_DEFINITION_KEY)
                .build();
    }

    private DccControlledFileMasterDO oldMaster() {
        return DccControlledFileMasterDO.builder()
                .id(700L)
                .categoryId(10L)
                .fileName("OLD-SOP")
                .fileNumber("DOC-OLD")
                .currentActiveControlledFileId(900L)
                .build();
    }

    private DccControlledFileMetadataUpdateReqVO updateReq() {
        DccControlledFileMetadataUpdateReqVO reqVO = new DccControlledFileMetadataUpdateReqVO();
        reqVO.setProductName("离心泵");
        reqVO.setFileName("NEW-SOP");
        reqVO.setProductCode("PRD20260604001");
        reqVO.setFileNumber("DOC-NEW");
        reqVO.setCategoryId(11L);
        reqVO.setDirectoryId(31L);
        return reqVO;
    }

    private DccFileDirectoryDO directory(Long id, Long parentId) {
        return DccFileDirectoryDO.builder()
                .id(id)
                .parentId(parentId)
                .code("DIR-" + id)
                .name("目录-" + id)
                .active(Boolean.TRUE)
                .sort(1)
                .build();
    }
}
