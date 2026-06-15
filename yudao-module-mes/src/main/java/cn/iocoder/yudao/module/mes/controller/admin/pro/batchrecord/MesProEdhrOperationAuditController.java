package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrOperationAuditPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrOperationAuditRespVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionGateCommand;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionGateService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrOperationAuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrPermissionErrorCodeConstants.PRO_EDHR_PERMISSION_CONTEXT_MISSING;

@Tag(name = "管理后台 - MES eDHR 操作审计")
@RestController
@RequestMapping("/mes/pro/edhr-operation-audit")
@Validated
public class MesProEdhrOperationAuditController {

    @Resource
    private MesProEdhrOperationAuditService auditService;
    @Resource
    private MesProEdhrPermissionGateService permissionGateService;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('mes:pro-edhr-operation-audit:query')")
    public CommonResult<PageResult<MesProEdhrOperationAuditRespVO>> page(
            @Valid MesProEdhrOperationAuditPageReqVO reqVO) {
        requireAuditViewAbility(reqVO);
        return success(auditService.getPage(reqVO));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermission('mes:pro-edhr-operation-audit:query')")
    public CommonResult<MesProEdhrOperationAuditRespVO> get(@PathVariable("id") Long id) {
        MesProEdhrOperationAuditRespVO event = auditService.get(id);
        requireAuditViewAbility(event);
        return success(event);
    }

    private void requireAuditViewAbility(MesProEdhrOperationAuditPageReqVO reqVO) {
        if (reqVO == null || StrUtil.isBlank(reqVO.getObjectType()) || StrUtil.isBlank(reqVO.getObjectId())) {
            throw exception(PRO_EDHR_PERMISSION_CONTEXT_MISSING);
        }
        requireAuditViewAbility(reqVO.getObjectType(), reqVO.getObjectId(), reqVO.getBatchExecutionId(),
                reqVO.getExecutionId(), reqVO.getWorkTaskId(), reqVO.getRouteId(), reqVO.getRouteProcessId(),
                reqVO.getReportId(), reqVO.getRecordCategory());
    }

    private void requireAuditViewAbility(MesProEdhrOperationAuditRespVO event) {
        if (event == null || StrUtil.isBlank(event.getObjectType()) || StrUtil.isBlank(event.getObjectId())) {
            throw exception(PRO_EDHR_PERMISSION_CONTEXT_MISSING);
        }
        requireAuditViewAbility(event.getObjectType(), event.getObjectId(), event.getBatchExecutionId(),
                event.getExecutionId(), event.getWorkTaskId(), event.getRouteId(), event.getRouteProcessId(),
                event.getReportId(), event.getRecordCategory());
    }

    private void requireAuditViewAbility(String objectType, String objectId, Long batchExecutionId, Long executionId,
                                         Long workTaskId, Long routeId, Long routeProcessId, String reportId,
                                         String recordCategory) {
        permissionGateService.requireAbility(new MesProEdhrPermissionGateCommand()
                .setObjectType(objectType)
                .setObjectId(objectId)
                .setAbility("AUDIT_VIEW")
                .setBatchExecutionId(batchExecutionId)
                .setExecutionId(executionId)
                .setWorkTaskId(workTaskId)
                .setRouteId(routeId)
                .setRouteProcessId(routeProcessId)
                .setReportId(reportId)
                .setRecordCategory(recordCategory)
                .setPermissionCode("mes:pro-edhr-operation-audit:query")
                .setActionName("查询 eDHR 操作审计"));
    }
}
