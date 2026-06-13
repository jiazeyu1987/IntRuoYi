package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.permission.DccProductVisibilityMapper;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

@Component
public class DccControlledFileProductVisibilityService {

    @Resource
    private DccProductVisibilityMapper productVisibilityMapper;
    @Resource
    private DccControlledFileCategoryPermissionSupport permissionSupport;

    public boolean canViewFile(Long userId, DccControlledFileDO file) {
        if (file == null) {
            return false;
        }
        DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation evaluation =
                permissionSupport.evaluateCategoryPermission(file.getCategoryId(), userId,
                        DccFileCategoryPermissionActionEnum.VIEW);
        if (!evaluation.allowed()) {
            return false;
        }
        if (!evaluation.productGroupScopedOnly()) {
            return true;
        }
        Long productMasterId = file.getProductMasterId();
        Long tenantId = TenantContextHolder.getTenantId();
        return productMasterId != null && tenantId != null
                && productVisibilityMapper.existsActiveProductBinding(tenantId, userId, productMasterId);
    }

}
