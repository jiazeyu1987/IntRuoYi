package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrOperationAuditPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrOperationAuditRespVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionGateService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrOperationAuditService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionErrorCodeConstants.PRO_EDHR_PERMISSION_CONTEXT_MISSING;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProEdhrOperationAuditControllerTest {

    @Mock
    private MesProEdhrOperationAuditService auditService;
    @Mock
    private MesProEdhrPermissionGateService permissionGateService;
    @InjectMocks
    private MesProEdhrOperationAuditController controller;

    @Test
    void pageAndGet_delegateToAuditService() {
        MesProEdhrOperationAuditRespVO event = new MesProEdhrOperationAuditRespVO()
                .setId(1L)
                .setObjectType("BATCH_EXECUTION")
                .setObjectId("1001")
                .setOperationType("OPEN")
                .setResultStatus("SUCCESS")
                .setOccurredAt(LocalDateTime.of(2026, 6, 15, 16, 30));
        MesProEdhrOperationAuditPageReqVO reqVO = new MesProEdhrOperationAuditPageReqVO()
                .setBatchExecutionId(1001L)
                .setObjectType("BATCH_EXECUTION")
                .setObjectId("1001");
        when(auditService.getPage(reqVO)).thenReturn(new PageResult<>(List.of(event), 1L));
        when(auditService.get(1L)).thenReturn(event);

        assertSame(event, controller.page(reqVO).getData().getList().get(0));
        assertSame(event, controller.get(1L).getData());

        verify(auditService).getPage(reqVO);
        verify(auditService).get(1L);
        verify(permissionGateService, times(2)).requireAbility(argThat(command ->
                "BATCH_EXECUTION".equals(command.getObjectType())
                        && "1001".equals(command.getObjectId())
                        && "AUDIT_VIEW".equals(command.getAbility())
                        && "mes:pro-edhr-operation-audit:query".equals(command.getPermissionCode())));
    }

    @Test
    void page_missingObjectContextFailsFast() {
        ServiceException exception = assertThrows(ServiceException.class,
                () -> controller.page(new MesProEdhrOperationAuditPageReqVO()));

        assertEquals(PRO_EDHR_PERMISSION_CONTEXT_MISSING.getCode(), exception.getCode());
        verify(auditService, never()).getPage(any());
    }

    @Test
    void contractMappings_matchOperationAuditQueryEndpoints() throws Exception {
        Method page = MesProEdhrOperationAuditController.class.getDeclaredMethod("page",
                MesProEdhrOperationAuditPageReqVO.class);
        assertArrayEquals(new String[]{"/page"}, page.getAnnotation(GetMapping.class).value());
        assertEquals("@ss.hasPermission('mes:pro-edhr-operation-audit:query')",
                page.getAnnotation(PreAuthorize.class).value());

        Method get = MesProEdhrOperationAuditController.class.getDeclaredMethod("get", Long.class);
        assertArrayEquals(new String[]{"/{id}"}, get.getAnnotation(GetMapping.class).value());
        assertEquals("id", get.getParameters()[0].getAnnotation(PathVariable.class).value());
        assertEquals("@ss.hasPermission('mes:pro-edhr-operation-audit:query')",
                get.getAnnotation(PreAuthorize.class).value());
    }
}
