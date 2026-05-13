package cn.iocoder.yudao.module.dcc.controller.admin.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileWithdrawReqVO;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileBinary;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileFinalizationService;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileUploadService;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileWorkflowService;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileUploadReqVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "管理后台 - DCC 受控文件工作流")
@RestController
@RequestMapping("/dcc/controlled-files")
@Validated
public class DccControlledFileController {

    @Resource
    private DccControlledFileWorkflowService workflowService;
    @Resource
    private DccControlledFileFinalizationService finalizationService;
    @Resource
    private DccControlledFileUploadService uploadService;

    @PostMapping("/upload-original")
    @Operation(summary = "上传 DCC 原始文件")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:submit')")
    public CommonResult<DccControlledFileUploadRespVO> uploadOriginalFile(@Valid FileUploadReqVO reqVO) throws Exception {
        return success(uploadService.uploadOriginalFile(reqVO));
    }

    @PostMapping("/submit")
    @Operation(summary = "提交受控文件审批")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:submit')")
    public CommonResult<Long> submitControlledFile(@Valid @RequestBody DccControlledFileSubmitReqVO reqVO) {
        return success(workflowService.submitControlledFile(getLoginUserId(), reqVO));
    }

    @GetMapping("/page")
    @Operation(summary = "获取受控文件分页")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<PageResult<DccControlledFileRespVO>> getControlledFilePage(@Valid DccControlledFilePageReqVO reqVO) {
        return success(workflowService.getControlledFilePage(getLoginUserId(), reqVO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取受控文件详情")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<DccControlledFileRespVO> getControlledFile(@PathVariable("id") Long id) {
        return success(workflowService.getControlledFile(id));
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "撤回受控文件审批")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:submit')")
    public CommonResult<Boolean> withdrawControlledFile(@PathVariable("id") Long id,
                                                        @Valid @RequestBody DccControlledFileWithdrawReqVO reqVO) {
        workflowService.withdrawControlledFile(getLoginUserId(), id, reqVO);
        return success(true);
    }

    @PostMapping("/{id}/stamp-retry")
    @Operation(summary = "重试受控文件盖章")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:stamp:retry')")
    public CommonResult<Boolean> retryControlledFileStamp(@PathVariable("id") Long id) {
        finalizationService.retryStamp(id);
        return success(true);
    }

    @GetMapping("/{id}/preview")
    @Operation(summary = "预览受控文件")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:preview')")
    public ResponseEntity<byte[]> previewControlledFile(@PathVariable("id") Long id) {
        DccControlledFileBinary binary = finalizationService.readPreviewFile(getLoginUserId(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(binary.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(binary.fileName()).build().toString())
                .body(binary.bytes());
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "下载受控文件")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:download')")
    public ResponseEntity<byte[]> downloadControlledFile(@PathVariable("id") Long id) {
        DccControlledFileBinary binary = finalizationService.readDownloadFile(getLoginUserId(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(binary.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(binary.fileName()).build().toString())
                .body(binary.bytes());
    }
}
