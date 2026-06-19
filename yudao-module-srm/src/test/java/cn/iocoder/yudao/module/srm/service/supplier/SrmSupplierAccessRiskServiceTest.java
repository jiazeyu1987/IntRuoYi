package cn.iocoder.yudao.module.srm.service.supplier;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.srm.controller.admin.supplieraccess.vo.*;
import cn.iocoder.yudao.module.srm.controller.admin.supplierrisk.vo.SrmSupplierRiskResolveReqVO;
import cn.iocoder.yudao.module.srm.controller.admin.supplierrisk.vo.SrmSupplierRiskSaveReqVO;
import cn.iocoder.yudao.module.srm.dal.dataobject.supplier.SrmErpSupplierDO;
import cn.iocoder.yudao.module.srm.dal.dataobject.supplier.SrmSupplierAccessDO;
import cn.iocoder.yudao.module.srm.dal.mysql.supplier.SrmErpSupplierMapper;
import cn.iocoder.yudao.module.srm.dal.mysql.supplier.SrmSupplierAccessMapper;
import cn.iocoder.yudao.module.srm.enums.supplier.SrmSupplierAccessStatusEnum;
import cn.iocoder.yudao.module.srm.enums.supplier.SrmSupplierRiskLevelEnum;
import cn.iocoder.yudao.module.srm.enums.supplier.SrmSupplierRiskSourceTypeEnum;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.context.annotation.Import;

import jakarta.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockStatic;

@Import(SrmSupplierAccessRiskServiceImpl.class)
class SrmSupplierAccessRiskServiceTest extends BaseDbUnitTest {

    @Resource
    private SrmSupplierAccessRiskServiceImpl supplierAccessRiskService;
    @Resource
    private SrmErpSupplierMapper erpSupplierMapper;
    @Resource
    private SrmSupplierAccessMapper supplierAccessMapper;

    @Test
    void checkSupplierEligibility_shouldPassForApprovedEnabledSupplierWithoutOpenHighRisk() {
        insertSupplier(100L, "合格供应商");

        Long accessId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            accessId = supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(100L, "首次准入"));
        }
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(11L, "auditor")) {
            supplierAccessRiskService.approveSupplierAccess(buildAuditReq(accessId, "审核通过"));
        }

        SrmSupplierEligibilityRespVO result = supplierAccessRiskService.checkSupplierEligibility(100L);

        assertTrue(result.getEligible());
        assertEquals(SrmSupplierAccessStatusEnum.APPROVED.getStatus(), result.getAccessStatus());
        assertEquals(0L, result.getOpenHighRiskCount());
        assertNull(result.getBlockedReason());
    }

    @Test
    void checkSupplierEligibility_shouldBlockWhenAccessPending() {
        insertSupplier(101L, "待审供应商");
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(101L, "待审核"));
        }

        SrmSupplierEligibilityRespVO result = supplierAccessRiskService.checkSupplierEligibility(101L);

        assertFalse(result.getEligible());
        assertTrue(result.getBlockedReason().contains("待审核"));
    }

    @Test
    void checkSupplierEligibility_shouldBlockWhenAccessDisabled() {
        insertSupplier(102L, "停用供应商");
        Long accessId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            accessId = supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(102L, "创建"));
        }
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(11L, "auditor")) {
            supplierAccessRiskService.approveSupplierAccess(buildAuditReq(accessId, "通过"));
            supplierAccessRiskService.enableSupplierAccess(buildEnableReq(accessId, false, "暂停合作"));
        }

        SrmSupplierEligibilityRespVO result = supplierAccessRiskService.checkSupplierEligibility(102L);

        assertFalse(result.getEligible());
        assertTrue(result.getBlockedReason().contains("停用"));
    }

    @Test
    void checkSupplierEligibility_shouldBlockWhenOpenHighRiskExistsAndKeepTraceability() {
        insertSupplier(103L, "高风险供应商");
        Long accessId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            accessId = supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(103L, "创建"));
        }
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(11L, "auditor")) {
            supplierAccessRiskService.approveSupplierAccess(buildAuditReq(accessId, "通过"));
        }
        Long riskId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(12L, "risk-owner")) {
            riskId = supplierAccessRiskService.createSupplierRisk(buildRiskSaveReq(103L, accessId));
        }

        SrmSupplierEligibilityRespVO blocked = supplierAccessRiskService.checkSupplierEligibility(103L);

        assertFalse(blocked.getEligible());
        assertEquals(1L, blocked.getOpenHighRiskCount());
        assertTrue(blocked.getBlockedReason().contains("ACCESS-103"));
        assertTrue(blocked.getOpenHighRiskSources().get(0).contains("准入申请-103"));

        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(13L, "resolver")) {
            SrmSupplierRiskResolveReqVO resolveReqVO = new SrmSupplierRiskResolveReqVO();
            resolveReqVO.setId(riskId);
            resolveReqVO.setResolutionRemark("已补齐资质");
            supplierAccessRiskService.resolveSupplierRisk(resolveReqVO);
        }

        SrmSupplierEligibilityRespVO resolved = supplierAccessRiskService.checkSupplierEligibility(103L);
        assertTrue(resolved.getEligible());
        assertEquals(0L, resolved.getOpenHighRiskCount());
    }

    @Test
    void validateSupplierEligible_shouldBlockWhenCurrentTenantHasNoAccessRecord() {
        insertSupplier(104L, "未建档供应商");
        ServiceException exception = assertThrows(ServiceException.class,
                () -> supplierAccessRiskService.validateSupplierEligible(104L));

        assertTrue(exception.getMessage().contains("当前租户"));
    }

    @Test
    void createSupplierAccess_shouldFailWhenReferenceSupplierBelongsToAnotherTenant() {
        insertSupplier(105L, "其他租户供应商", 2L);

        ServiceException exception;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            exception = assertThrows(ServiceException.class,
                    () -> supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(105L, "cross-tenant")));
        }

        assertTrue(exception.getMessage().contains("不属于当前租户"));
    }

    @Test
    void approveSupplierAccess_shouldFailWhenSubmitterAuditsSelf() {
        insertSupplier(106L, "自审供应商");
        Long accessId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            accessId = supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(106L, "首次准入"));
        }

        ServiceException exception;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            exception = assertThrows(ServiceException.class,
                    () -> supplierAccessRiskService.approveSupplierAccess(buildAuditReq(accessId, "自审通过")));
        }

        assertTrue(exception.getMessage().contains("不能自审"));
        assertEquals(SrmSupplierAccessStatusEnum.PENDING.getStatus(),
                supplierAccessMapper.selectById(accessId).getAccessStatus());
    }

    @Test
    void approveSupplierAccess_shouldFailWhenOpenHighRiskExists() {
        insertSupplier(107L, "高风险待审供应商");
        Long accessId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            accessId = supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(107L, "首次准入"));
        }
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(12L, "risk-owner")) {
            supplierAccessRiskService.createSupplierRisk(buildRiskSaveReq(107L, accessId));
        }

        ServiceException exception;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(11L, "auditor")) {
            exception = assertThrows(ServiceException.class,
                    () -> supplierAccessRiskService.approveSupplierAccess(buildAuditReq(accessId, "忽略风险通过")));
        }

        assertTrue(exception.getMessage().contains("未处理高风险"));
        assertEquals(SrmSupplierAccessStatusEnum.PENDING.getStatus(),
                supplierAccessMapper.selectById(accessId).getAccessStatus());
    }

    @Test
    void resolveSupplierRisk_shouldFailWhenResolutionRemarkIsBlank() {
        insertSupplier(108L, "风险处理说明供应商");
        Long accessId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(10L, "creator")) {
            accessId = supplierAccessRiskService.createSupplierAccess(buildAccessSaveReq(108L, "首次准入"));
        }
        Long riskId;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(12L, "risk-owner")) {
            riskId = supplierAccessRiskService.createSupplierRisk(buildRiskSaveReq(108L, accessId));
        }

        SrmSupplierRiskResolveReqVO resolveReqVO = new SrmSupplierRiskResolveReqVO();
        resolveReqVO.setId(riskId);
        resolveReqVO.setResolutionRemark(" ");

        ServiceException exception;
        try (MockedStatic<SecurityFrameworkUtils> ignored = mockLoginUser(13L, "resolver")) {
            exception = assertThrows(ServiceException.class,
                    () -> supplierAccessRiskService.resolveSupplierRisk(resolveReqVO));
        }

        assertTrue(exception.getMessage().contains("处理说明"));
        assertFalse(supplierAccessRiskService.checkSupplierEligibility(108L).getEligible());
    }

    private void insertSupplier(Long id, String name) {
        insertSupplier(id, name, 1L);
    }

    private void insertSupplier(Long id, String name, Long tenantId) {
        erpSupplierMapper.insert(SrmErpSupplierDO.builder()
                .id(id)
                .name(name)
                .status(CommonStatusEnum.ENABLE.getStatus())
                .tenantId(tenantId)
                .build());
    }

    private static SrmSupplierAccessSaveReqVO buildAccessSaveReq(Long supplierId, String remark) {
        SrmSupplierAccessSaveReqVO reqVO = new SrmSupplierAccessSaveReqVO();
        reqVO.setSupplierId(supplierId);
        reqVO.setAccessRemark(remark);
        return reqVO;
    }

    private static SrmSupplierAccessAuditReqVO buildAuditReq(Long id, String remark) {
        SrmSupplierAccessAuditReqVO reqVO = new SrmSupplierAccessAuditReqVO();
        reqVO.setId(id);
        reqVO.setAuditRemark(remark);
        return reqVO;
    }

    private static SrmSupplierAccessEnableReqVO buildEnableReq(Long id, boolean enabled, String remark) {
        SrmSupplierAccessEnableReqVO reqVO = new SrmSupplierAccessEnableReqVO();
        reqVO.setId(id);
        reqVO.setEnabled(enabled);
        reqVO.setOperationRemark(remark);
        return reqVO;
    }

    private static SrmSupplierRiskSaveReqVO buildRiskSaveReq(Long supplierId, Long supplierAccessId) {
        SrmSupplierRiskSaveReqVO reqVO = new SrmSupplierRiskSaveReqVO();
        reqVO.setSupplierId(supplierId);
        reqVO.setSupplierAccessId(supplierAccessId);
        reqVO.setRiskLevel(SrmSupplierRiskLevelEnum.HIGH.getLevel());
        reqVO.setSourceType(SrmSupplierRiskSourceTypeEnum.ACCESS_REQUEST.getType());
        reqVO.setSourceId(supplierAccessId);
        reqVO.setSourceCode("ACCESS-" + supplierId);
        reqVO.setSourceName("准入申请-" + supplierId);
        reqVO.setRiskDescription("资质文件过期");
        reqVO.setRiskRemark("等待补充");
        return reqVO;
    }

    private MockedStatic<SecurityFrameworkUtils> mockLoginUser(Long userId, String nickname) {
        MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class);
        mocked.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(userId);
        mocked.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn(nickname);
        return mocked;
    }
}
