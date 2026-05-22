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
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - MES 批记录执行")
@RestController
@RequestMapping("/mes/pro/batch-record-execution")
@Validated
public class MesProBatchRecordExecutionController {

    @Resource
    private MesProBatchRecordExecutionService executionService;

    @GetMapping("/entry-context")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-execution:create')")
    public CommonResult<MesProBatchRecordExecutionEntryContextRespVO> getEntryContext(
            @Valid MesProBatchRecordExecutionEntryContextReqVO reqVO) {
        return success(executionService.getEntryContext(reqVO));
    }

    @PostMapping("/open-or-create-by-context")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-execution:create')")
    public CommonResult<MesProBatchRecordExecutionOpenOrCreateByContextRespVO> openOrCreateByContext(
            @Valid @RequestBody MesProBatchRecordExecutionOpenOrCreateByContextReqVO reqVO) {
        return success(executionService.openOrCreateByContext(reqVO));
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-execution:query')")
    public CommonResult<PageResult<MesProBatchRecordExecutionRespVO>> getExecutionPage(
            @Valid MesProBatchRecordExecutionPageReqVO pageReqVO) {
        return success(executionService.getBatchRecordExecutionPage(pageReqVO));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-execution:query')")
    public CommonResult<MesProBatchRecordExecutionRespVO> getExecution(@RequestParam("id") Long id) {
        return success(executionService.getBatchRecordExecution(id));
    }

    @PutMapping("/save-draft")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-execution:update')")
    public CommonResult<Boolean> saveDraft(@Valid @RequestBody MesProBatchRecordExecutionSaveDraftReqVO reqVO) {
        executionService.saveBatchRecordExecutionDraft(reqVO);
        return success(true);
    }

    @PutMapping("/submit")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-execution:update')")
    public CommonResult<Boolean> submit(@Valid @RequestBody MesProBatchRecordExecutionSubmitReqVO reqVO) {
        executionService.submitBatchRecordExecution(reqVO);
        return success(true);
    }
}
