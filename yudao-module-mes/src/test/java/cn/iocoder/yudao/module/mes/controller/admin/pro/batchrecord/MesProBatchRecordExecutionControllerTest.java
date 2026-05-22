package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSaveDraftReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSubmitReqVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProBatchRecordExecutionControllerTest {

    @Mock
    private MesProBatchRecordExecutionService executionService;

    @InjectMocks
    private MesProBatchRecordExecutionController executionController;

    @Test
    void pageGetSaveDraftSubmit_delegateToService() {
        MesProBatchRecordExecutionRespVO detail = new MesProBatchRecordExecutionRespVO();
        when(executionService.getBatchRecordExecution(1L)).thenReturn(detail);
        when(executionService.getBatchRecordExecutionPage(any()))
                .thenReturn(new PageResult<>(List.of(detail), 1L));

        assertSame(detail, executionController.getExecution(1L).getData());
        assertEquals(1L, executionController.getExecutionPage(new MesProBatchRecordExecutionPageReqVO())
                .getData().getTotal());

        MesProBatchRecordExecutionSaveDraftReqVO saveDraftReqVO = new MesProBatchRecordExecutionSaveDraftReqVO();
        CommonResult<Boolean> saveResult = executionController.saveDraft(saveDraftReqVO);
        assertTrue(saveResult.getData());
        verify(executionService).saveBatchRecordExecutionDraft(saveDraftReqVO);

        MesProBatchRecordExecutionSubmitReqVO submitReqVO = new MesProBatchRecordExecutionSubmitReqVO()
                .setId(1L)
                .setPassword("secret")
                .setComment("submit note");
        CommonResult<Boolean> submitResult = executionController.submit(submitReqVO);
        assertTrue(submitResult.getData());
        verify(executionService).submitBatchRecordExecution(submitReqVO);
    }

    @Test
    void entryContextAndOpen_delegateToService() {
        MesProBatchRecordExecutionEntryContextRespVO entryRespVO = new MesProBatchRecordExecutionEntryContextRespVO()
                .setRouteProcessId(11L)
                .setProcessCode("PROC-11")
                .setProcessName("焊接")
                .setWorkstationCode("WS-11")
                .setWorkstationName("焊接工位")
                .setBatchRecordReportId("report-11")
                .setBatchRecordReportCode("EBR-11")
                .setBatchRecordReportName("执行报表")
                .setBatchCode("BATCH-11")
                .setCanOpen(true)
                .setBindingResolved(true)
                .setActiveExecutionId(88L)
                .setActiveExecutionStatus(1)
                .setActiveContextKey("0:1:2:3:4:BATCH-11");
        when(executionService.getEntryContext(any())).thenReturn(entryRespVO);

        MesProBatchRecordExecutionOpenOrCreateByContextRespVO openRespVO =
                new MesProBatchRecordExecutionOpenOrCreateByContextRespVO().setId(88L).setCreated(false)
                        .setActiveContextKey("0:1:2:3:4:BATCH-11");
        when(executionService.openOrCreateByContext(any())).thenReturn(openRespVO);

        assertSame(entryRespVO, executionController.getEntryContext(new MesProBatchRecordExecutionEntryContextReqVO()).getData());
        assertSame(openRespVO, executionController.openOrCreateByContext(new MesProBatchRecordExecutionOpenOrCreateByContextReqVO()).getData());
    }

    @Test
    void contractMappings_matchLockedPhaseTwoEndpoints() throws Exception {
        Method pageMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("getExecutionPage",
                MesProBatchRecordExecutionPageReqVO.class);
        assertArrayEquals(new String[]{"/page"}, pageMethod.getAnnotation(GetMapping.class).value());

        Method getMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("getExecution", Long.class);
        assertArrayEquals(new String[]{"/get"}, getMethod.getAnnotation(GetMapping.class).value());
        assertEquals("id", getMethod.getParameters()[0].getAnnotation(RequestParam.class).value());

        Method saveDraftMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("saveDraft",
                MesProBatchRecordExecutionSaveDraftReqVO.class);
        assertArrayEquals(new String[]{"/save-draft"}, saveDraftMethod.getAnnotation(PutMapping.class).value());

        Method submitMethod = MesProBatchRecordExecutionController.class.getDeclaredMethod("submit",
                MesProBatchRecordExecutionSubmitReqVO.class);
        assertArrayEquals(new String[]{"/submit"}, submitMethod.getAnnotation(PutMapping.class).value());
    }

    @Test
    void contractMappings_requireEdhrContextEndpointsAndSignatureAwareSubmit() {
        Class<?> entryReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextReqVO");
        Class<?> openReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");

        Method entryContextMethod = requireMethod(MesProBatchRecordExecutionController.class, "getEntryContext", entryReqClass);
        GetMapping entryGetMapping = requireAnnotation(entryContextMethod, GetMapping.class);
        assertArrayEquals(new String[]{"/entry-context"}, entryGetMapping.value());
        assertEquals("@ss.hasPermission('mes:pro-batch-record-execution:create')",
                entryContextMethod.getAnnotation(PreAuthorize.class).value());

        Method openMethod = requireMethod(MesProBatchRecordExecutionController.class, "openOrCreateByContext", openReqClass);
        PostMapping openPostMapping = requireAnnotation(openMethod, PostMapping.class);
        assertArrayEquals(new String[]{"/open-or-create-by-context"}, openPostMapping.value());
        assertEquals("@ss.hasPermission('mes:pro-batch-record-execution:create')",
                openMethod.getAnnotation(PreAuthorize.class).value());

        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getCanOpen");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getBindingResolved");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getActiveExecutionId");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getActiveExecutionStatus");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getActiveContextKey");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getProcessCode");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getProcessName");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getWorkstationCode");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getWorkstationName");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getBatchRecordReportCode");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getBatchRecordReportName");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getRouteCode");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO"),
                "getRouteName");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextRespVO"),
                "getCreated");
        requireMethod(requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextRespVO"),
                "getActiveContextKey");
        requireMethod(MesProBatchRecordExecutionSubmitReqVO.class, "getPassword");
        requireMethod(MesProBatchRecordExecutionService.class, "submitBatchRecordExecution",
                MesProBatchRecordExecutionSubmitReqVO.class);
    }

    @Test
    void contractMappings_shouldNotExposeLegacyCreateTemplateEndpoint() {
        boolean legacyEndpointExposed = Arrays.stream(MesProBatchRecordExecutionController.class.getDeclaredMethods())
                .anyMatch(method -> {
                    PostMapping postMapping = method.getAnnotation(PostMapping.class);
                    if (postMapping == null) {
                        return false;
                    }
                    return Arrays.asList(postMapping.value()).contains("/legacy-create-from-template");
                });
        assertEquals(false, legacyEndpointExposed);
    }

    private Class<?> requireClass(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException ex) {
            return fail("Expected controller contract class to exist: " + className, ex);
        }
    }

    private Method requireMethod(Class<?> type, String methodName, Class<?>... parameterTypes) {
        try {
            return type.getDeclaredMethod(methodName, parameterTypes);
        } catch (NoSuchMethodException ex) {
            try {
                return type.getMethod(methodName, parameterTypes);
            } catch (NoSuchMethodException nested) {
                return fail("Expected method to exist: " + type.getName() + "#" + methodName, nested);
            }
        }
    }

    private <A extends java.lang.annotation.Annotation> A requireAnnotation(Method method, Class<A> annotationType) {
        A annotation = method.getAnnotation(annotationType);
        assertNotNull(annotation, "Expected annotation " + annotationType.getSimpleName() + " on " + method.getName());
        return annotation;
    }
}
