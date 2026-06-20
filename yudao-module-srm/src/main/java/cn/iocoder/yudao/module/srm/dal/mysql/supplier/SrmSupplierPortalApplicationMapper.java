package cn.iocoder.yudao.module.srm.dal.mysql.supplier;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.srm.controller.admin.supplierportal.vo.SrmSupplierPortalApplicationPageReqVO;
import cn.iocoder.yudao.module.srm.dal.dataobject.supplier.SrmSupplierPortalApplicationDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SrmSupplierPortalApplicationMapper extends BaseMapperX<SrmSupplierPortalApplicationDO> {

    default SrmSupplierPortalApplicationDO selectByUserId(Long tenantId, Long userId) {
        return selectOne(new LambdaQueryWrapperX<SrmSupplierPortalApplicationDO>()
                .eq(SrmSupplierPortalApplicationDO::getTenantId, tenantId)
                .eq(SrmSupplierPortalApplicationDO::getUserId, userId)
                .orderByDesc(SrmSupplierPortalApplicationDO::getId)
                .last("LIMIT 1"));
    }

    default List<SrmSupplierPortalApplicationDO> selectApprovedListBySupplierId(Long tenantId, Long supplierId) {
        return selectList(new LambdaQueryWrapperX<SrmSupplierPortalApplicationDO>()
                .eq(SrmSupplierPortalApplicationDO::getTenantId, tenantId)
                .eq(SrmSupplierPortalApplicationDO::getSupplierId, supplierId)
                .eq(SrmSupplierPortalApplicationDO::getApplicationStatus, "APPROVED")
                .orderByDesc(SrmSupplierPortalApplicationDO::getId));
    }

    default PageResult<SrmSupplierPortalApplicationDO> selectPage(SrmSupplierPortalApplicationPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<SrmSupplierPortalApplicationDO>()
                .likeIfPresent(SrmSupplierPortalApplicationDO::getCompanyName, reqVO.getCompanyName())
                .likeIfPresent(SrmSupplierPortalApplicationDO::getContactName, reqVO.getContactName())
                .eqIfPresent(SrmSupplierPortalApplicationDO::getApplicationStatus, reqVO.getApplicationStatus())
                .orderByDesc(SrmSupplierPortalApplicationDO::getSubmittedTime)
                .orderByDesc(SrmSupplierPortalApplicationDO::getId));
    }
}
