package cn.iocoder.yudao.module.erp.controller.admin.finance;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfigSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherConfiguredProcessReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherPreviewRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherProcessRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherProcessReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong.FenbeitongVoucherSaveRespVO;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherConfigService;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherIntegrationService;
import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherProcessCommand;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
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

@Tag(name = "管理后台 - 分贝通金蝶凭证")
@RestController
@RequestMapping("/erp/fenbeitong-voucher")
@Validated
public class FenbeitongVoucherController {

    @Resource
    private FenbeitongVoucherIntegrationService voucherIntegrationService;

    @Resource
    private FenbeitongVoucherConfigService voucherConfigService;

    @PostMapping("/preview-fixed-json")
    @Operation(summary = "预览固定分贝通 JSON 生成的金蝶凭证")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:query')")
    public CommonResult<FenbeitongVoucherPreviewRespVO> previewFixedJson(
            @Valid @RequestBody FenbeitongVoucherProcessReqVO request) {
        return success(FenbeitongVoucherPreviewRespVO.from(
                voucherIntegrationService.previewFixedJson(request.toCommand())));
    }

    @PostMapping("/save-fixed-json")
    @Operation(summary = "保存固定分贝通 JSON 生成的金蝶草稿凭证")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:save')")
    public CommonResult<FenbeitongVoucherSaveRespVO> saveFixedJson(
            @Valid @RequestBody FenbeitongVoucherProcessReqVO request) {
        return success(FenbeitongVoucherSaveRespVO.from(
                voucherIntegrationService.saveFixedJson(request.toCommand())));
    }

    @GetMapping("/process/get")
    @Operation(summary = "按来源 ID 查询分贝通凭证处理记录")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:query')")
    public CommonResult<FenbeitongVoucherProcessRespVO> getProcessBySourceId(
            @RequestParam("sourceId") String sourceId) {
        return success(FenbeitongVoucherProcessRespVO.from(
                voucherIntegrationService.getProcessBySourceId(sourceId)));
    }

    @GetMapping("/erp-view")
    @Operation(summary = "只读查看金蝶凭证原始模型")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:query')")
    public CommonResult<JsonNode> viewErpVoucher(
            @RequestParam("erpFid") String erpFid) {
        return success(voucherIntegrationService.viewErpVoucher(erpFid));
    }

    @GetMapping("/erp-business-info")
    @Operation(summary = "只读查询金蝶凭证业务对象元数据")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:config')")
    public CommonResult<JsonNode> queryErpVoucherBusinessInfo() {
        return success(voucherIntegrationService.queryErpVoucherBusinessInfo());
    }

    @GetMapping("/config/get")
    @Operation(summary = "获取分贝通金蝶凭证映射配置")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:query')")
    public CommonResult<FenbeitongVoucherConfigRespVO> getConfig() {
        return success(voucherConfigService.getConfig());
    }

    @PutMapping("/config/save")
    @Operation(summary = "保存分贝通金蝶凭证映射配置")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:config')")
    public CommonResult<Boolean> saveConfig(
            @Valid @RequestBody FenbeitongVoucherConfigSaveReqVO request) {
        voucherConfigService.saveConfig(request);
        return success(true);
    }

    @PostMapping("/preview-configured-fixed-json")
    @Operation(summary = "使用已保存映射配置预览固定 JSON 凭证")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:query')")
    public CommonResult<FenbeitongVoucherPreviewRespVO>
            previewConfiguredFixedJson(
                    @Valid @RequestBody
                    FenbeitongVoucherConfiguredProcessReqVO request) {
        FenbeitongVoucherProcessCommand command =
                voucherConfigService.buildCommand(
                        request.getFixedJson(),
                        request.getVoucherDate(),
                        request.getYear(),
                        request.getPeriod());
        return success(FenbeitongVoucherPreviewRespVO.from(
                voucherIntegrationService.previewFixedJson(command)));
    }

    @PostMapping("/save-configured-fixed-json")
    @Operation(summary = "使用已保存映射配置保存固定 JSON 草稿凭证")
    @PreAuthorize("@ss.hasPermission('erp:fenbeitong-voucher:save')")
    public CommonResult<FenbeitongVoucherSaveRespVO>
            saveConfiguredFixedJson(
                    @Valid @RequestBody
                    FenbeitongVoucherConfiguredProcessReqVO request) {
        FenbeitongVoucherProcessCommand command =
                voucherConfigService.buildCommand(
                        request.getFixedJson(),
                        request.getVoucherDate(),
                        request.getYear(),
                        request.getPeriod());
        return success(FenbeitongVoucherSaveRespVO.from(
                voucherIntegrationService.saveFixedJson(command)));
    }

}
