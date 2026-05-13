package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportParseRespVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordTemplateImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - MES 批记录模板导入")
@RestController
@RequestMapping("/mes/pro/batch-record-template/import")
@Validated
public class MesProBatchRecordTemplateImportController {

    @Resource
    private MesProBatchRecordTemplateImportService importService;

    @PostMapping("/parse")
    @Operation(summary = "解析批记录模板导入预览")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-template:import')")
    public CommonResult<MesProBatchRecordTemplateImportParseRespVO> parse(
            @RequestParam("file") MultipartFile file) throws Exception {
        return success(importService.parseImportPreview(file));
    }

    @PostMapping("/commit")
    @Operation(summary = "提交批记录模板导入")
    @PreAuthorize("@ss.hasPermission('mes:pro-batch-record-template:import')")
    public CommonResult<MesProBatchRecordTemplateImportCommitRespVO> commit(
            @Valid @RequestBody MesProBatchRecordTemplateImportCommitReqVO reqVO) {
        return success(importService.commitImport(reqVO));
    }
}
