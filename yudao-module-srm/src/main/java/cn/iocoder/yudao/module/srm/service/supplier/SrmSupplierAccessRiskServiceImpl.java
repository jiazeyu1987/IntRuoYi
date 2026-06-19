package cn.iocoder.yudao.module.srm.service.supplier;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.srm.controller.admin.supplieraccess.vo.*;
import cn.iocoder.yudao.module.srm.controller.admin.supplierrisk.vo.*;
import cn.iocoder.yudao.module.srm.dal.dataobject.supplier.SrmErpSupplierDO;
import cn.iocoder.yudao.module.srm.dal.dataobject.supplier.SrmSupplierAccessDO;
import cn.iocoder.yudao.module.srm.dal.dataobject.supplier.SrmSupplierRiskDO;
import cn.iocoder.yudao.module.srm.dal.mysql.supplier.SrmErpSupplierMapper;
import cn.iocoder.yudao.module.srm.dal.mysql.supplier.SrmSupplierAccessMapper;
import cn.iocoder.yudao.module.srm.dal.mysql.supplier.SrmSupplierRiskMapper;
import cn.iocoder.yudao.module.srm.enums.supplier.SrmSupplierAccessStatusEnum;
import cn.iocoder.yudao.module.srm.enums.supplier.SrmSupplierRiskLevelEnum;
import cn.iocoder.yudao.module.srm.enums.supplier.SrmSupplierRiskSourceTypeEnum;
import cn.iocoder.yudao.module.srm.enums.supplier.SrmSupplierRiskStatusEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.srm.enums.ErrorCodeConstants.*;

@Service
@Validated
public class SrmSupplierAccessRiskServiceImpl implements SrmSupplierAccessRiskService {

    @Resource
    private SrmSupplierAccessMapper supplierAccessMapper;
    @Resource
    private SrmSupplierRiskMapper supplierRiskMapper;
    @Resource(name = "srmErpSupplierMapper")
    private SrmErpSupplierMapper srmErpSupplierMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSupplierAccess(SrmSupplierAccessSaveReqVO createReqVO) {
        SrmErpSupplierDO supplier = validateReferenceSupplier(createReqVO.getSupplierId());
        validateSupplierAccessDuplicate(null, createReqVO.getSupplierId());
        Long userId = getRequiredLoginUserId();
        String nickname = getRequiredLoginUserNickname();
        LocalDateTime now = LocalDateTime.now();

        SrmSupplierAccessDO access = BeanUtils.toBean(createReqVO, SrmSupplierAccessDO.class);
        access.setTenantId(getRequiredTenantId());
        access.setAccessStatus(SrmSupplierAccessStatusEnum.PENDING.getStatus());
        access.setEnabled(true);
        access.setSubmittedBy(userId);
        access.setSubmittedName(nickname);
        access.setSubmittedTime(now);
        access.setAuditBy(null);
        access.setAuditName(null);
        access.setAuditTime(null);
        access.setAuditRemark(null);
        access.setDisabledBy(null);
        access.setDisabledName(null);
        access.setDisabledTime(null);
        supplierAccessMapper.insert(access);
        return access.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSupplierAccess(SrmSupplierAccessSaveReqVO updateReqVO) {
        SrmSupplierAccessDO access = validateSupplierAccessExists(updateReqVO.getId());
        validateReferenceSupplier(updateReqVO.getSupplierId());
        validateSupplierAccessDuplicate(updateReqVO.getId(), updateReqVO.getSupplierId());

        access.setSupplierId(updateReqVO.getSupplierId());
        access.setAccessRemark(updateReqVO.getAccessRemark());
        supplierAccessMapper.updateById(access);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveSupplierAccess(SrmSupplierAccessAuditReqVO auditReqVO) {
        SrmSupplierAccessDO access = validateSupplierAccessExists(auditReqVO.getId());
        validateReferenceSupplier(access.getSupplierId());
        Long userId = getRequiredLoginUserId();
        String nickname = getRequiredLoginUserNickname();
        validateNotSelfAudit(access, userId);
        if (!supplierRiskMapper.selectOpenHighRiskListBySupplierId(getRequiredTenantId(), access.getSupplierId()).isEmpty()) {
            throw exception(SUPPLIER_ACCESS_APPROVE_HIGH_RISK_BLOCKED);
        }
        access.setAccessStatus(SrmSupplierAccessStatusEnum.APPROVED.getStatus());
        access.setEnabled(true);
        access.setAuditBy(userId);
        access.setAuditName(nickname);
        access.setAuditTime(LocalDateTime.now());
        access.setAuditRemark(auditReqVO.getAuditRemark());
        supplierAccessMapper.updateById(access);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectSupplierAccess(SrmSupplierAccessAuditReqVO auditReqVO) {
        SrmSupplierAccessDO access = validateSupplierAccessExists(auditReqVO.getId());
        Long userId = getRequiredLoginUserId();
        String nickname = getRequiredLoginUserNickname();
        validateNotSelfAudit(access, userId);
        if (StrUtil.isBlank(auditReqVO.getAuditRemark())) {
            throw exception(SUPPLIER_ACCESS_REJECT_REMARK_REQUIRED);
        }
        access.setAccessStatus(SrmSupplierAccessStatusEnum.REJECTED.getStatus());
        access.setAuditBy(userId);
        access.setAuditName(nickname);
        access.setAuditTime(LocalDateTime.now());
        access.setAuditRemark(auditReqVO.getAuditRemark());
        supplierAccessMapper.updateById(access);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enableSupplierAccess(SrmSupplierAccessEnableReqVO enableReqVO) {
        SrmSupplierAccessDO access = validateSupplierAccessExists(enableReqVO.getId());
        Long userId = getRequiredLoginUserId();
        String nickname = getRequiredLoginUserNickname();
        if (Boolean.FALSE.equals(enableReqVO.getEnabled()) && StrUtil.isBlank(enableReqVO.getOperationRemark())) {
            throw exception(SUPPLIER_ACCESS_DISABLE_REASON_REQUIRED);
        }
        access.setEnabled(enableReqVO.getEnabled());
        access.setAuditRemark(StrUtil.blankToDefault(enableReqVO.getOperationRemark(), access.getAuditRemark()));
        if (Boolean.FALSE.equals(enableReqVO.getEnabled())) {
            access.setDisabledBy(userId);
            access.setDisabledName(nickname);
            access.setDisabledTime(LocalDateTime.now());
        } else {
            access.setDisabledBy(null);
            access.setDisabledName(null);
            access.setDisabledTime(null);
        }
        supplierAccessMapper.updateById(access);
    }

    @Override
    public PageResult<SrmSupplierAccessRespVO> getSupplierAccessPage(SrmSupplierAccessPageReqVO pageReqVO) {
        Collection<Long> matchedSupplierIds = resolveSupplierIds(pageReqVO.getSupplierName());
        PageResult<SrmSupplierAccessDO> pageResult = supplierAccessMapper.selectPage(pageReqVO, matchedSupplierIds);
        return new PageResult<>(buildSupplierAccessRespList(pageResult.getList()), pageResult.getTotal());
    }

    @Override
    public SrmSupplierEligibilityRespVO checkSupplierEligibility(Long supplierId) {
        LocalDateTime checkedTime = LocalDateTime.now();
        Long tenantId = getRequiredTenantId();
        SrmSupplierAccessDO access = supplierAccessMapper.selectBySupplierId(tenantId, supplierId);
        List<SrmSupplierRiskDO> openHighRisks = supplierRiskMapper.selectOpenHighRiskListBySupplierId(tenantId, supplierId);

        SrmSupplierEligibilityRespVO respVO = new SrmSupplierEligibilityRespVO();
        respVO.setSupplierId(supplierId);
        respVO.setCheckedTime(checkedTime);
        respVO.setOpenHighRiskCount((long) openHighRisks.size());
        respVO.setOpenHighRiskSources(buildRiskSources(openHighRisks));

        SrmErpSupplierDO supplier = srmErpSupplierMapper.selectById(supplierId);
        if (supplier == null) {
            respVO.setEligible(false);
            respVO.setBlockedReason(exception(SUPPLIER_REFERENCE_NOT_EXISTS, supplierId).getMessage());
            return respVO;
        }
        if (!Objects.equals(supplier.getTenantId(), tenantId)) {
            respVO.setEligible(false);
            respVO.setBlockedReason(exception(SUPPLIER_REFERENCE_CROSS_TENANT, supplier.getName()).getMessage());
            return respVO;
        }
        respVO.setSupplierName(supplier.getName());
        if (CommonStatusEnum.isDisable(supplier.getStatus())) {
            respVO.setEligible(false);
            respVO.setBlockedReason(exception(SUPPLIER_REFERENCE_DISABLED, supplier.getName()).getMessage());
            return respVO;
        }
        if (access == null) {
            respVO.setEligible(false);
            respVO.setBlockedReason("当前租户尚未建立该供应商的准入档案");
            return respVO;
        }

        respVO.setAccessStatus(access.getAccessStatus());
        respVO.setAccessStatusLabel(SrmSupplierAccessStatusEnum.getLabel(access.getAccessStatus()));
        respVO.setEnabled(access.getEnabled());

        if (!SrmSupplierAccessStatusEnum.APPROVED.getStatus().equals(access.getAccessStatus())) {
            respVO.setEligible(false);
            respVO.setBlockedReason("供应商准入状态为" + SrmSupplierAccessStatusEnum.getLabel(access.getAccessStatus()));
            return respVO;
        }
        if (Boolean.FALSE.equals(access.getEnabled())) {
            respVO.setEligible(false);
            respVO.setBlockedReason("供应商准入档案已停用");
            return respVO;
        }
        if (!openHighRisks.isEmpty()) {
            respVO.setEligible(false);
            respVO.setBlockedReason("供应商存在未处理高风险：" + String.join("；", respVO.getOpenHighRiskSources()));
            return respVO;
        }
        respVO.setEligible(true);
        respVO.setBlockedReason(null);
        return respVO;
    }

    @Override
    public void validateSupplierEligible(Long supplierId) {
        SrmSupplierEligibilityRespVO result = checkSupplierEligibility(supplierId);
        if (!Boolean.TRUE.equals(result.getEligible())) {
            throw exception(SUPPLIER_ELIGIBILITY_BLOCKED, result.getBlockedReason());
        }
    }

    @Override
    public List<SrmSupplierReferenceRespVO> getReferenceSupplierList(String keyword) {
        Long tenantId = getRequiredTenantId();
        return srmErpSupplierMapper.selectEnabledListByKeyword(keyword).stream()
                .filter(supplier -> Objects.equals(supplier.getTenantId(), tenantId))
                .map(supplier -> {
                    SrmSupplierReferenceRespVO respVO = new SrmSupplierReferenceRespVO();
                    respVO.setId(supplier.getId());
                    respVO.setName(supplier.getName());
                    return respVO;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSupplierRisk(SrmSupplierRiskSaveReqVO createReqVO) {
        validateReferenceSupplier(createReqVO.getSupplierId());
        validateRiskLevel(createReqVO.getRiskLevel());
        validateRiskSourceType(createReqVO.getSourceType());
        if (createReqVO.getSupplierAccessId() != null) {
            SrmSupplierAccessDO access = validateSupplierAccessExists(createReqVO.getSupplierAccessId());
            if (!Objects.equals(access.getSupplierId(), createReqVO.getSupplierId())) {
                throw exception(SUPPLIER_ACCESS_SUPPLIER_MISMATCH);
            }
        }

        Long userId = getRequiredLoginUserId();
        String nickname = getRequiredLoginUserNickname();
        LocalDateTime now = LocalDateTime.now();

        SrmSupplierRiskDO risk = BeanUtils.toBean(createReqVO, SrmSupplierRiskDO.class);
        risk.setTenantId(getRequiredTenantId());
        risk.setRiskStatus(SrmSupplierRiskStatusEnum.OPEN.getStatus());
        risk.setReportedBy(userId);
        risk.setReportedName(nickname);
        risk.setReportedTime(now);
        risk.setResolvedBy(null);
        risk.setResolvedName(null);
        risk.setResolvedTime(null);
        risk.setResolutionRemark(null);
        supplierRiskMapper.insert(risk);
        return risk.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolveSupplierRisk(SrmSupplierRiskResolveReqVO resolveReqVO) {
        SrmSupplierRiskDO risk = validateSupplierRiskExists(resolveReqVO.getId());
        if (SrmSupplierRiskStatusEnum.RESOLVED.getStatus().equals(risk.getRiskStatus())) {
            throw exception(SUPPLIER_RISK_ALREADY_RESOLVED);
        }
        if (StrUtil.isBlank(resolveReqVO.getResolutionRemark())) {
            throw exception(SUPPLIER_RISK_RESOLUTION_REMARK_REQUIRED);
        }
        Long userId = getRequiredLoginUserId();
        String nickname = getRequiredLoginUserNickname();
        risk.setRiskStatus(SrmSupplierRiskStatusEnum.RESOLVED.getStatus());
        risk.setResolvedBy(userId);
        risk.setResolvedName(nickname);
        risk.setResolvedTime(LocalDateTime.now());
        risk.setResolutionRemark(resolveReqVO.getResolutionRemark());
        supplierRiskMapper.updateById(risk);
    }

    @Override
    public PageResult<SrmSupplierRiskRespVO> getSupplierRiskPage(SrmSupplierRiskPageReqVO pageReqVO) {
        Collection<Long> matchedSupplierIds = resolveSupplierIds(pageReqVO.getSupplierName());
        PageResult<SrmSupplierRiskDO> pageResult = supplierRiskMapper.selectPage(pageReqVO, matchedSupplierIds);
        return new PageResult<>(buildSupplierRiskRespList(pageResult.getList()), pageResult.getTotal());
    }

    private SrmSupplierAccessDO validateSupplierAccessExists(Long id) {
        SrmSupplierAccessDO access = supplierAccessMapper.selectById(id);
        if (access == null || !Objects.equals(access.getTenantId(), getRequiredTenantId())) {
            throw exception(SUPPLIER_ACCESS_NOT_EXISTS);
        }
        return access;
    }

    private SrmSupplierRiskDO validateSupplierRiskExists(Long id) {
        SrmSupplierRiskDO risk = supplierRiskMapper.selectById(id);
        if (risk == null || !Objects.equals(risk.getTenantId(), getRequiredTenantId())) {
            throw exception(SUPPLIER_RISK_NOT_EXISTS);
        }
        return risk;
    }

    private SrmErpSupplierDO validateReferenceSupplier(Long supplierId) {
        SrmErpSupplierDO supplier = srmErpSupplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw exception(SUPPLIER_REFERENCE_NOT_EXISTS, supplierId);
        }
        if (!Objects.equals(supplier.getTenantId(), getRequiredTenantId())) {
            throw exception(SUPPLIER_REFERENCE_CROSS_TENANT, supplier.getName());
        }
        if (CommonStatusEnum.isDisable(supplier.getStatus())) {
            throw exception(SUPPLIER_REFERENCE_DISABLED, supplier.getName());
        }
        return supplier;
    }

    private void validateSupplierAccessDuplicate(Long id, Long supplierId) {
        SrmSupplierAccessDO existing = supplierAccessMapper.selectBySupplierId(getRequiredTenantId(), supplierId);
        if (existing != null && !Objects.equals(existing.getId(), id)) {
            throw exception(SUPPLIER_ACCESS_DUPLICATE);
        }
    }

    private void validateRiskLevel(String riskLevel) {
        if (!SrmSupplierRiskLevelEnum.contains(riskLevel)) {
            throw exception(SUPPLIER_RISK_LEVEL_INVALID, riskLevel);
        }
    }

    private void validateRiskSourceType(String sourceType) {
        if (!SrmSupplierRiskSourceTypeEnum.contains(sourceType)) {
            throw exception(SUPPLIER_RISK_SOURCE_TYPE_INVALID, sourceType);
        }
    }

    private Long getRequiredLoginUserId() {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            throw exception(SUPPLIER_LOGIN_CONTEXT_MISSING);
        }
        return userId;
    }

    private String getRequiredLoginUserNickname() {
        String nickname = SecurityFrameworkUtils.getLoginUserNickname();
        if (StrUtil.isBlank(nickname)) {
            throw exception(SUPPLIER_LOGIN_CONTEXT_MISSING);
        }
        return nickname;
    }

    private Long getRequiredTenantId() {
        return TenantContextHolder.getRequiredTenantId();
    }

    private Collection<Long> resolveSupplierIds(String supplierName) {
        if (StrUtil.isBlank(supplierName)) {
            return null;
        }
        Long tenantId = getRequiredTenantId();
        return srmErpSupplierMapper.selectListByKeyword(supplierName).stream()
                .filter(supplier -> Objects.equals(supplier.getTenantId(), tenantId))
                .map(SrmErpSupplierDO::getId)
                .collect(Collectors.toList());
    }

    private List<SrmSupplierAccessRespVO> buildSupplierAccessRespList(List<SrmSupplierAccessDO> accessList) {
        Map<Long, SrmErpSupplierDO> supplierMap = buildSupplierMap(accessList.stream()
                .map(SrmSupplierAccessDO::getSupplierId)
                .collect(Collectors.toSet()));
        return accessList.stream().map(access -> {
            SrmErpSupplierDO supplier = supplierMap.get(access.getSupplierId());
            Long openHighRiskCount = supplierRiskMapper.selectOpenHighRiskCountBySupplierId(access.getSupplierId());
            SrmSupplierAccessRespVO respVO = new SrmSupplierAccessRespVO();
            respVO.setId(access.getId());
            respVO.setSupplierId(access.getSupplierId());
            respVO.setSupplierName(resolveSupplierName(access.getSupplierId(), supplier));
            respVO.setAccessStatus(access.getAccessStatus());
            respVO.setAccessStatusLabel(SrmSupplierAccessStatusEnum.getLabel(access.getAccessStatus()));
            respVO.setEnabled(access.getEnabled());
            respVO.setAccessRemark(access.getAccessRemark());
            respVO.setOpenHighRiskCount(openHighRiskCount);
            respVO.setEligibilitySummary(resolveEligibilitySummary(access, openHighRiskCount));
            respVO.setSubmittedName(access.getSubmittedName());
            respVO.setSubmittedTime(access.getSubmittedTime());
            respVO.setAuditName(access.getAuditName());
            respVO.setAuditTime(access.getAuditTime());
            respVO.setAuditRemark(access.getAuditRemark());
            respVO.setDisabledName(access.getDisabledName());
            respVO.setDisabledTime(access.getDisabledTime());
            respVO.setCreateTime(access.getCreateTime());
            return respVO;
        }).collect(Collectors.toList());
    }

    private List<SrmSupplierRiskRespVO> buildSupplierRiskRespList(List<SrmSupplierRiskDO> riskList) {
        Map<Long, SrmErpSupplierDO> supplierMap = buildSupplierMap(riskList.stream()
                .map(SrmSupplierRiskDO::getSupplierId)
                .collect(Collectors.toSet()));
        return riskList.stream().map(risk -> {
            SrmErpSupplierDO supplier = supplierMap.get(risk.getSupplierId());
            SrmSupplierRiskRespVO respVO = new SrmSupplierRiskRespVO();
            respVO.setId(risk.getId());
            respVO.setSupplierId(risk.getSupplierId());
            respVO.setSupplierName(resolveSupplierName(risk.getSupplierId(), supplier));
            respVO.setRiskLevel(risk.getRiskLevel());
            respVO.setRiskLevelLabel(SrmSupplierRiskLevelEnum.getLabel(risk.getRiskLevel()));
            respVO.setRiskStatus(risk.getRiskStatus());
            respVO.setRiskStatusLabel(SrmSupplierRiskStatusEnum.getLabel(risk.getRiskStatus()));
            respVO.setSourceType(risk.getSourceType());
            respVO.setSourceTypeLabel(SrmSupplierRiskSourceTypeEnum.getLabel(risk.getSourceType()));
            respVO.setSourceId(risk.getSourceId());
            respVO.setSourceCode(risk.getSourceCode());
            respVO.setSourceName(risk.getSourceName());
            respVO.setRiskDescription(risk.getRiskDescription());
            respVO.setRiskRemark(risk.getRiskRemark());
            respVO.setReportedName(risk.getReportedName());
            respVO.setReportedTime(risk.getReportedTime());
            respVO.setResolvedName(risk.getResolvedName());
            respVO.setResolvedTime(risk.getResolvedTime());
            respVO.setResolutionRemark(risk.getResolutionRemark());
            return respVO;
        }).collect(Collectors.toList());
    }

    private Map<Long, SrmErpSupplierDO> buildSupplierMap(Set<Long> supplierIds) {
        Long tenantId = getRequiredTenantId();
        return srmErpSupplierMapper.selectListByIds(supplierIds).stream()
                .filter(supplier -> Objects.equals(supplier.getTenantId(), tenantId))
                .collect(Collectors.toMap(SrmErpSupplierDO::getId, supplier -> supplier));
    }

    private void validateNotSelfAudit(SrmSupplierAccessDO access, Long auditUserId) {
        if (Objects.equals(access.getSubmittedBy(), auditUserId)) {
            throw exception(SUPPLIER_ACCESS_SELF_AUDIT_FORBIDDEN);
        }
    }

    private String resolveSupplierName(Long supplierId, SrmErpSupplierDO supplier) {
        return supplier != null ? supplier.getName() : "ERP供应商缺失#" + supplierId;
    }

    private String resolveEligibilitySummary(SrmSupplierAccessDO access, Long openHighRiskCount) {
        if (!SrmSupplierAccessStatusEnum.APPROVED.getStatus().equals(access.getAccessStatus())) {
            return "未准入";
        }
        if (Boolean.FALSE.equals(access.getEnabled())) {
            return "已停用";
        }
        if (openHighRiskCount != null && openHighRiskCount > 0) {
            return "高风险阻断";
        }
        return "合格";
    }

    private List<String> buildRiskSources(List<SrmSupplierRiskDO> riskList) {
        return riskList.stream()
                .map(risk -> {
                    String sourceTypeLabel = SrmSupplierRiskSourceTypeEnum.getLabel(risk.getSourceType());
                    String sourceName = StrUtil.blankToDefault(risk.getSourceName(), sourceTypeLabel);
                    String sourceCode = StrUtil.blankToDefault(risk.getSourceCode(), "未登记来源编码");
                    return sourceTypeLabel + " / " + sourceName + " / " + sourceCode;
                })
                .collect(Collectors.toList());
    }
}
