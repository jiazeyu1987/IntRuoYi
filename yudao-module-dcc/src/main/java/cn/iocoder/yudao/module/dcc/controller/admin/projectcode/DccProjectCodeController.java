package cn.iocoder.yudao.module.dcc.controller.admin.projectcode;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeExportExcelVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportConfirmReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportExcelVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportPreviewRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeRespVO;
import cn.iocoder.yudao.module.dcc.service.projectcode.DccProjectCodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.EXPORT;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - DCC 项目代码基础数据")
@RestController
@RequestMapping("/dcc/project-codes")
@Validated
public class DccProjectCodeController {

    @Resource
    private DccProjectCodeService projectCodeService;

    @GetMapping("/page")
    @Operation(summary = "获得 DCC 项目代码分页")
    @PreAuthorize("@ss.hasPermission('dcc:project-code:query')")
    public CommonResult<PageResult<DccProjectCodeRespVO>> getProjectCodePage(
            @Valid DccProjectCodePageReqVO pageReqVO) {
        return success(BeanUtils.toBean(projectCodeService.getProjectCodePage(pageReqVO), DccProjectCodeRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出 DCC 项目代码")
    @PreAuthorize("@ss.hasPermission('dcc:project-code:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportProjectCodeExcel(@Valid DccProjectCodePageReqVO exportReqVO,
                                       HttpServletResponse response) throws IOException {
        List<DccProjectCodeExportExcelVO> list = projectCodeService.getExportList(exportReqVO);
        ExcelUtils.write(response, "项目代码.xlsx", "DCC基础数据", DccProjectCodeExportExcelVO.class, list);
    }

    @GetMapping("/import-template")
    @Operation(summary = "获得 DCC 项目代码导入模板")
    @PreAuthorize("@ss.hasPermission('dcc:project-code:import')")
    public void getImportTemplate(HttpServletResponse response) throws IOException {
        List<DccProjectCodeImportExcelVO> list = List.of(DccProjectCodeImportExcelVO.builder()
                .docControlNo("DCC-001")
                .projectName("示例项目")
                .projectCode("CODE-001")
                .category("类别")
                .commissionedProduction("√")
                .projectLeader("负责人")
                .projectEngineer("工程师")
                .storageLocation("新N")
                .priority("高")
                .build());
        ExcelUtils.write(response, "项目代码导入模板.xlsx", "DCC基础数据", DccProjectCodeImportExcelVO.class, list);
    }

    @PostMapping("/import-preview")
    @Operation(summary = "预览 DCC 项目代码全量导入")
    @PreAuthorize("@ss.hasPermission('dcc:project-code:import')")
    public CommonResult<DccProjectCodeImportPreviewRespVO> previewImport(@RequestParam("file") MultipartFile file)
            throws Exception {
        return success(projectCodeService.previewImport(file));
    }

    @PostMapping("/import-confirm")
    @Operation(summary = "确认 DCC 项目代码全量导入")
    @PreAuthorize("@ss.hasPermission('dcc:project-code:import')")
    public CommonResult<DccProjectCodeImportPreviewRespVO> confirmImport(
            @Valid @RequestBody DccProjectCodeImportConfirmReqVO reqVO) {
        return success(projectCodeService.confirmImport(reqVO.getBatchId()));
    }
}
