package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.permission.DccProductVisibilityMapper;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class DccControlledFileProductVisibilityServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccProductVisibilityMapper productVisibilityMapper;
    @Mock
    private DccControlledFileCategoryPermissionSupport permissionSupport;

    @InjectMocks
    private DccControlledFileProductVisibilityService productVisibilityService;

    @AfterEach
    void clearTenantContext() {
        TenantContextHolder.clear();
    }

    @Test
    void canViewFile_allowsGlobalCategoryMatchWithoutProductGroupBinding() {
        DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation evaluation =
                DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation.allowedGlobal();
        when(permissionSupport.evaluateCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(evaluation);

        assertTrue(productVisibilityService.canViewFile(99L, file(10L, 200L)));
    }

    @Test
    void canViewFile_rejectsProductGroupScopedMatchWhenProductIsOutsideUserGroup() {
        DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation evaluation =
                DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation.allowedProductGroupScoped();
        TenantContextHolder.setTenantId(31L);
        when(permissionSupport.evaluateCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(evaluation);
        when(productVisibilityMapper.existsActiveProductBinding(31L, 99L, 200L)).thenReturn(false);

        assertFalse(productVisibilityService.canViewFile(99L, file(10L, 200L)));
    }

    @Test
    void canViewFile_allowsProductGroupScopedMatchWhenProductIsInsideUserGroup() {
        DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation evaluation =
                DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation.allowedProductGroupScoped();
        TenantContextHolder.setTenantId(31L);
        when(permissionSupport.evaluateCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(evaluation);
        when(productVisibilityMapper.existsActiveProductBinding(31L, 99L, 200L)).thenReturn(true);

        assertTrue(productVisibilityService.canViewFile(99L, file(10L, 200L)));
    }

    @Test
    void canViewFile_rejectsProductGroupScopedMatchWhenFileHasNoProduct() {
        DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation evaluation =
                DccControlledFileCategoryPermissionSupport.CategoryPermissionEvaluation.allowedProductGroupScoped();
        TenantContextHolder.setTenantId(31L);
        when(permissionSupport.evaluateCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.VIEW))
                .thenReturn(evaluation);

        assertFalse(productVisibilityService.canViewFile(99L, file(10L, null)));
    }

    private DccControlledFileDO file(Long categoryId, Long productMasterId) {
        return DccControlledFileDO.builder()
                .categoryId(categoryId)
                .productMasterId(productMasterId)
                .build();
    }
}
