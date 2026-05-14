package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.DccControlledFileController;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileObsoleteReqVO;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFilePreviewDownloadApiTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileWorkflowService workflowService;
    @Mock
    private DccControlledFileFinalizationService finalizationService;
    @Mock
    private DccControlledFileUploadService uploadService;
    @Mock
    private DccControlledFileQueryService queryService;
    @Mock
    private DccControlledFileObsoleteService obsoleteService;
    @Mock
    private DccTrainingAssignmentAckService trainingAssignmentAckService;

    @InjectMocks
    private DccControlledFileController controller;

    @Test
    void previewControlledFile_delegatesToQueryService() {
        when(queryService.readPreviewFile(99L, 900L))
                .thenReturn(new DccControlledFileBinary("sample.pdf", "application/pdf", "pdf".getBytes()));

        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            ResponseEntity<byte[]> response = controller.previewControlledFile(900L);

            assertEquals("application/pdf", response.getHeaders().getContentType().toString());
            assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("inline"));
            verify(queryService).readPreviewFile(99L, 900L);
        }
    }

    @Test
    void downloadControlledFile_delegatesToQueryService() {
        when(queryService.readDownloadFile(99L, 901L))
                .thenReturn(new DccControlledFileBinary("sample.pdf", "application/pdf", "pdf".getBytes()));

        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            ResponseEntity<byte[]> response = controller.downloadControlledFile(901L);

            assertEquals("application/pdf", response.getHeaders().getContentType().toString());
            assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("attachment"));
            verify(queryService).readDownloadFile(99L, 901L);
        }
    }

    @Test
    void obsoleteControlledFile_delegatesToObsoleteServiceWithoutPassword() {
        DccControlledFileObsoleteReqVO reqVO = new DccControlledFileObsoleteReqVO();
        reqVO.setReason("Replace with newer revision");

        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            CommonResult<Boolean> result = controller.obsoleteControlledFile(902L, reqVO);

            assertTrue(Boolean.TRUE.equals(result.getData()));
            verify(obsoleteService).obsoleteControlledFile(99L, 902L, reqVO);
        }
    }

    @Test
    void acknowledgeTraining_delegatesToAckService() {
        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            CommonResult<Boolean> result = controller.acknowledgeTraining(903L);

            assertTrue(Boolean.TRUE.equals(result.getData()));
            verify(trainingAssignmentAckService).acknowledgeTraining(99L, 903L);
        }
    }
}
