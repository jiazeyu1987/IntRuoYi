package cn.iocoder.yudao.module.dcc.controller.admin.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRoutePreviewReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRoutePreviewRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadPreviewReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileWithdrawReqVO;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileBinary;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileFinalizationService;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileUploadService;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileWorkflowService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "Admin - DCC Controlled Files")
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

    @PostMapping("/upload-preview")
    @Operation(summary = "Upload one preview PDF before submit")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:submit')")
    public CommonResult<DccControlledFileUploadRespVO> uploadPreviewFile(@Valid DccControlledFileUploadPreviewReqVO reqVO)
            throws Exception {
        return success(uploadService.uploadPreviewFile(reqVO));
    }

    @PostMapping("/route-preview")
    @Operation(summary = "Preview the resolved submit route")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:submit')")
    public CommonResult<List<DccControlledFileRoutePreviewRespVO>> previewRoute(@Valid @RequestBody DccControlledFileRoutePreviewReqVO reqVO) {
        return success(workflowService.previewRoute(reqVO.getCategoryId()));
    }

    @PostMapping("/submit")
    @Operation(summary = "Submit a controlled file revision")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:submit')")
    public CommonResult<Long> submitControlledFile(@Valid @RequestBody DccControlledFileSubmitReqVO reqVO) {
        return success(workflowService.submitControlledFile(getLoginUserId(), reqVO));
    }

    @GetMapping("/page")
    @Operation(summary = "Get controlled file page")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<PageResult<DccControlledFileRespVO>> getControlledFilePage(@Valid DccControlledFilePageReqVO reqVO) {
        return success(workflowService.getControlledFilePage(getLoginUserId(), reqVO));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get controlled file detail")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<DccControlledFileRespVO> getControlledFile(@PathVariable("id") Long id) {
        return success(workflowService.getControlledFile(id));
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "Withdraw a pending controlled file revision")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:submit')")
    public CommonResult<Boolean> withdrawControlledFile(@PathVariable("id") Long id,
                                                        @Valid @RequestBody DccControlledFileWithdrawReqVO reqVO) {
        workflowService.withdrawControlledFile(getLoginUserId(), id, reqVO);
        return success(true);
    }

    @PostMapping("/{id}/stamp-retry")
    @Operation(summary = "Retry controlled file finalization")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:stamp:retry')")
    public CommonResult<Boolean> retryControlledFileStamp(@PathVariable("id") Long id) {
        finalizationService.retryStamp(id);
        return success(true);
    }

    @GetMapping("/{id}/preview")
    @Operation(summary = "Preview controlled file")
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
    @Operation(summary = "Download controlled file")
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
