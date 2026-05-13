package cn.iocoder.yudao.module.dcc.controller.admin.category;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryDirectoryBindingSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccFileCategoryRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccFileCategorySaveReqVO;
import cn.iocoder.yudao.module.dcc.service.category.DccFileCategoryAdminService;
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

@Tag(name = "管理后台 - DCC 文件类别")
@RestController
@RequestMapping("/dcc/file-categories")
@Validated
public class DccFileCategoryController {

    @Resource
    private DccFileCategoryAdminService categoryAdminService;

    @GetMapping
    @Operation(summary = "获取文件类别列表")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:query')")
    public CommonResult<List<DccFileCategoryRespVO>> getCategoryList() {
        var bindingMap = categoryAdminService.getCategoryDirectoryBindingMap();
        return success(convertList(categoryAdminService.getCategoryList(), item -> {
            DccFileCategoryRespVO respVO = BeanUtils.toBean(item, DccFileCategoryRespVO.class);
            respVO.setDirectoryId(bindingMap.get(item.getId()));
            return respVO;
        }));
    }

    @PostMapping
    @Operation(summary = "创建文件类别")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:category:manage')")
    public CommonResult<Long> createCategory(@Valid @RequestBody DccFileCategorySaveReqVO reqVO) {
        return success(categoryAdminService.createCategory(reqVO));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新文件类别")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:category:manage')")
    public CommonResult<Boolean> updateCategory(@PathVariable("id") Long id,
                                                @Valid @RequestBody DccFileCategorySaveReqVO reqVO) {
        reqVO.setId(id);
        categoryAdminService.updateCategory(reqVO);
        return success(true);
    }

    @PutMapping("/{id}/directory-binding")
    @Operation(summary = "更新类别目录绑定")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:category:manage')")
    public CommonResult<Boolean> bindDirectory(@PathVariable("id") Long id,
                                               @Valid @RequestBody DccCategoryDirectoryBindingSaveReqVO reqVO) {
        categoryAdminService.bindDirectory(id, reqVO);
        return success(true);
    }
}
