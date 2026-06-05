package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileProductNameRecognitionRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_EMPTY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_SOURCE_MISSING;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileProductNameRecognitionServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private FileService fileService;
    @Mock
    private PermissionApi permissionApi;
    @Mock
    private DccProductNameCodexCliClient codexCliClient;

    @InjectMocks
    private DccControlledFileProductNameRecognitionServiceImpl recognitionService;

    @Test
    void recognizeProductName_docControlRunsCodexAndPersistsProductName() throws Exception {
        byte[] sourceContent = new byte[] {1, 2, 3, 4};
        mockDocControl();
        when(controlledFileMapper.selectById(900L)).thenReturn(fileWithSource());
        when(fileService.getFile(321L)).thenReturn(sourceFile());
        when(fileService.getFileContent(28L, "qms/6.4-51.xls")).thenReturn(sourceContent);
        when(codexCliClient.recognizeProductName(any(DccProductNameRecognitionCommand.class)))
                .thenReturn("  万级净化车间沉降菌测试报告  ");
        when(controlledFileMapper.updateById(any(DccControlledFileDO.class))).thenReturn(1);

        DccControlledFileProductNameRecognitionRespVO respVO =
                recognitionService.recognizeProductName(99L, 900L);

        assertEquals(900L, respVO.getControlledFileId());
        assertEquals("万级净化车间沉降菌测试报告", respVO.getProductName());

        ArgumentCaptor<DccProductNameRecognitionCommand> commandCaptor =
                ArgumentCaptor.forClass(DccProductNameRecognitionCommand.class);
        verify(codexCliClient).recognizeProductName(commandCaptor.capture());
        assertEquals(900L, commandCaptor.getValue().controlledFileId());
        assertEquals(321L, commandCaptor.getValue().sourceFileId());
        assertEquals("6.4-51.xls", commandCaptor.getValue().sourceFileName());
        assertEquals("application/vnd.ms-excel", commandCaptor.getValue().contentType());
        assertArrayEquals(sourceContent, commandCaptor.getValue().sourceContent());

        ArgumentCaptor<DccControlledFileDO> updateCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper).updateById(updateCaptor.capture());
        assertEquals(900L, updateCaptor.getValue().getId());
        assertEquals("万级净化车间沉降菌测试报告", updateCaptor.getValue().getProductName());
    }

    @Test
    void recognizeProductName_superAdminRunsCodexAndPersistsProductName() throws Exception {
        byte[] sourceContent = new byte[] {5, 6};
        mockMetadataEditor();
        when(controlledFileMapper.selectById(900L)).thenReturn(fileWithSource());
        when(fileService.getFile(321L)).thenReturn(sourceFile());
        when(fileService.getFileContent(28L, "qms/6.4-51.xls")).thenReturn(sourceContent);
        when(codexCliClient.recognizeProductName(any(DccProductNameRecognitionCommand.class)))
                .thenReturn("冻干粉针");
        when(controlledFileMapper.updateById(any(DccControlledFileDO.class))).thenReturn(1);

        DccControlledFileProductNameRecognitionRespVO respVO =
                recognitionService.recognizeProductName(99L, 900L);

        assertEquals("冻干粉针", respVO.getProductName());
        verify(codexCliClient).recognizeProductName(any(DccProductNameRecognitionCommand.class));
        verify(controlledFileMapper).updateById(any(DccControlledFileDO.class));
    }

    @Test
    void recognizeProductName_nonDocControlRoleFailsBeforeReadingFile() {
        when(permissionApi.hasAnyRoles(99L, "doc_control", "super_admin"))
                .thenReturn(false);

        assertServiceException(() -> recognitionService.recognizeProductName(99L, 900L),
                CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED);

        verify(controlledFileMapper, never()).selectById(900L);
        verify(codexCliClient, never()).recognizeProductName(any(DccProductNameRecognitionCommand.class));
        verify(controlledFileMapper, never()).updateById(any(DccControlledFileDO.class));
    }

    @Test
    void recognizeProductName_missingSourceFileFailsBeforeCodexInvocation() {
        mockDocControl();
        when(controlledFileMapper.selectById(900L)).thenReturn(DccControlledFileDO.builder()
                .id(900L)
                .sourceFileId(null)
                .build());

        assertServiceException(() -> recognitionService.recognizeProductName(99L, 900L),
                CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_SOURCE_MISSING);

        verify(fileService, never()).getFile(any());
        verify(codexCliClient, never()).recognizeProductName(any(DccProductNameRecognitionCommand.class));
        verify(controlledFileMapper, never()).updateById(any(DccControlledFileDO.class));
    }

    @Test
    void recognizeProductName_blankCodexResultFailsWithoutUpdatingDatabase() throws Exception {
        mockDocControl();
        when(controlledFileMapper.selectById(900L)).thenReturn(fileWithSource());
        when(fileService.getFile(321L)).thenReturn(sourceFile());
        when(fileService.getFileContent(28L, "qms/6.4-51.xls")).thenReturn(new byte[] {1});
        when(codexCliClient.recognizeProductName(any(DccProductNameRecognitionCommand.class)))
                .thenReturn("  ");

        assertServiceException(() -> recognitionService.recognizeProductName(99L, 900L),
                CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_EMPTY);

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

    private DccControlledFileDO fileWithSource() {
        return DccControlledFileDO.builder()
                .id(900L)
                .sourceFileId(321L)
                .build();
    }

    private FileDO sourceFile() {
        return FileDO.builder()
                .id(321L)
                .configId(28L)
                .name("6.4-51.xls")
                .path("qms/6.4-51.xls")
                .type("application/vnd.ms-excel")
                .build();
    }
}
