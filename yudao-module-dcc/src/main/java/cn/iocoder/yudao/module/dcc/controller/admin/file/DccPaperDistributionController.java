package cn.iocoder.yudao.module.dcc.controller.admin.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.dcc.service.file.DccPaperDistributionAckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "Admin - DCC Paper Distribution")
@RestController
@RequestMapping("/dcc/controlled-files")
@Validated
public class DccPaperDistributionController {

    @Resource
    private DccPaperDistributionAckService paperDistributionAckService;

    @PostMapping("/{id}/paper-distributions/{distributionId}/acknowledge")
    @Operation(summary = "Acknowledge one paper distribution row")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<Boolean> acknowledgePaperDistribution(@PathVariable("id") Long id,
                                                              @PathVariable("distributionId") Long distributionId) {
        paperDistributionAckService.acknowledgePaperDistribution(getLoginUserId(), id, distributionId);
        return success(true);
    }

    @PostMapping("/{id}/paper-distributions/{distributionId}/recover")
    @Operation(summary = "Recover one paper distribution row")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<Boolean> recoverPaperDistribution(@PathVariable("id") Long id,
                                                          @PathVariable("distributionId") Long distributionId) {
        paperDistributionAckService.recoverPaperDistribution(getLoginUserId(), id, distributionId);
        return success(true);
    }
}
