package cn.iocoder.yudao.module.dcc.controller.admin.directory;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryAccessRuleRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryAccessRuleSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectoryRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.directory.vo.DccDirectorySaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;

@Tag(name = "管理后台 - DCC 目录")
@RestController
@RequestMapping("/dcc/directories")
@Validated
public class DccDirectoryController {

    @Resource
    private DccDirectoryAdminService directoryAdminService;

    @GetMapping("/tree")
    @Operation(summary = "获取 DCC 目录树")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<List<DccDirectoryRespVO>> getDirectoryTree() {
        List<DccFileDirectoryDO> directories = directoryAdminService.getDirectoryTree();
        return success(convertList(directories, item -> BeanUtils.toBean(item, DccDirectoryRespVO.class)));
    }

    @PostMapping
    @Operation(summary = "创建 DCC 目录")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:directory:manage')")
    public CommonResult<Long> createDirectory(@Valid @RequestBody DccDirectorySaveReqVO reqVO) {
        return success(directoryAdminService.createDirectory(reqVO));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新 DCC 目录")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:directory:manage')")
    public CommonResult<Boolean> updateDirectory(@PathVariable("id") Long id,
                                                 @Valid @RequestBody DccDirectorySaveReqVO reqVO) {
        reqVO.setId(id);
        directoryAdminService.updateDirectory(reqVO);
        return success(true);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取 DCC 目录详情")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<DccDirectoryRespVO> getDirectory(@PathVariable("id") Long id) {
        return success(BeanUtils.toBean(directoryAdminService.getDirectory(id), DccDirectoryRespVO.class));
    }

    @GetMapping("/{id}/access-rules")
    @Operation(summary = "获取目录访问规则")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:access-rule:manage')")
    public CommonResult<List<DccDirectoryAccessRuleRespVO>> getAccessRules(@PathVariable("id") Long id) {
        List<DccDirectoryAccessRuleDO> rules = directoryAdminService.getAccessRules(id);
        return success(convertList(rules, item -> BeanUtils.toBean(item, DccDirectoryAccessRuleRespVO.class)));
    }

    @PutMapping("/{id}/access-rules")
    @Operation(summary = "替换目录访问规则")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:access-rule:manage')")
    public CommonResult<Boolean> replaceAccessRules(@PathVariable("id") Long id,
                                                    @Valid @RequestBody List<DccDirectoryAccessRuleSaveReqVO> reqVOList) {
        directoryAdminService.replaceAccessRules(id, reqVOList);
        return success(true);
    }
}
