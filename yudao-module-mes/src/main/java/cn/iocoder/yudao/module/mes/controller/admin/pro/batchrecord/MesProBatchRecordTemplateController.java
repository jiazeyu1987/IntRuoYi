package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplatePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateUpdateReqVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordTemplateService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - MES 批记录模板")
@RestController
@RequestMapping("/mes/pro/batch-record-template")
@Validated
public class MesProBatchRecordTemplateController {

    @Resource
    private MesProBatchRecordTemplateService templateService;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-template:query')")
    public CommonResult<PageResult<MesProBatchRecordTemplateRespVO>> getTemplatePage(
            @Valid MesProBatchRecordTemplatePageReqVO pageReqVO) {
        return success(templateService.getBatchRecordTemplatePage(pageReqVO));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-template:query')")
    public CommonResult<MesProBatchRecordTemplateRespVO> getTemplate(@RequestParam("id") Long id) {
        return success(templateService.getBatchRecordTemplate(id));
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-template:update')")
    public CommonResult<Boolean> updateTemplate(@Valid @RequestBody MesProBatchRecordTemplateUpdateReqVO reqVO) {
        templateService.updateBatchRecordTemplate(reqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-template:delete')")
    public CommonResult<Boolean> deleteTemplate(@RequestParam("id") Long id) {
        templateService.deleteBatchRecordTemplate(id);
        return success(true);
    }
}
