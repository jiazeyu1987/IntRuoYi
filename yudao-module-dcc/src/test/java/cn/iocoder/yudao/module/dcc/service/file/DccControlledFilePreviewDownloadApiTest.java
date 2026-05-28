package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.DccControlledFileController;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledPreviewWatermarkOverlayRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledPreviewWatermarkRespVO;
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

    private static final String PREVIEW_WATERMARK_HEADER = "X-DCC-Preview-Watermark";
    private static final String ACCESS_EVENT_CODE_HEADER = "X-DCC-Access-Event-Code";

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
        when(queryService.readPreviewFile(99L, 900L,
                "viewer-token", "AE-20260528-0001", "WM-20260528-0001", "VT-1", "VN-1"))
                .thenReturn(new DccControlledFileBinary(
                        "sample.pdf",
                        "application/pdf",
                        "pdf".getBytes(),
                        DccControlledPreviewWatermarkRespVO.builder()
                                .label("受控预览")
                                .text("受控预览 sample.pdf")
                                .actorName("Quality User")
                                .actorAccount("quality.user")
                                .timestamp("2026-05-16 12:00:00")
                                .purpose("preview")
                                .overlay(DccControlledPreviewWatermarkOverlayRespVO.builder()
                                        .textColor("#6b7280")
                                        .opacity(0.18D)
                                        .rotationDeg(-24)
                                        .gapX(260)
                                        .gapY(180)
                                        .fontSize(18)
                                        .build())
                                .build()));

        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            ResponseEntity<byte[]> response = controller.previewControlledFile(900L,
                    "viewer-token", "AE-20260528-0001", "WM-20260528-0001", "VT-1", "VN-1");

            assertEquals("application/pdf", response.getHeaders().getContentType().toString());
            assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("inline"));
            assertTrue(response.getHeaders().containsKey(PREVIEW_WATERMARK_HEADER));
            assertEquals("AE-20260528-0001", response.getHeaders().getFirst(ACCESS_EVENT_CODE_HEADER));
            assertEquals(
                    PREVIEW_WATERMARK_HEADER + "," + ACCESS_EVENT_CODE_HEADER,
                    response.getHeaders().getFirst(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS));
            verify(queryService).readPreviewFile(99L, 900L,
                    "viewer-token", "AE-20260528-0001", "WM-20260528-0001", "VT-1", "VN-1");
        }
    }

    @Test
    void downloadControlledFile_delegatesToQueryService() {
        when(queryService.readDownloadFile(99L, 901L, true))
                .thenReturn(new DccControlledFileBinary("sample.pdf", "application/pdf", "pdf".getBytes(), null));

        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            ResponseEntity<byte[]> response = controller.downloadControlledFile(901L, true);

            assertEquals("application/pdf", response.getHeaders().getContentType().toString());
            assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("attachment"));
            verify(queryService).readDownloadFile(99L, 901L, true);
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

    @Test
    void releaseManualDistribution_delegatesToFinalizationService() {
        try (MockedStatic<SecurityFrameworkUtils> securityFrameworkUtilsMock = mockStatic(SecurityFrameworkUtils.class)) {
            securityFrameworkUtilsMock.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);

            CommonResult<Boolean> result = controller.releaseManualDistribution(904L);

            assertTrue(Boolean.TRUE.equals(result.getData()));
            verify(finalizationService).releaseManualDistribution(99L, 904L);
        }
    }
}
