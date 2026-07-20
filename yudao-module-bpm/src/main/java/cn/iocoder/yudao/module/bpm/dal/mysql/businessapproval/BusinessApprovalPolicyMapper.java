package cn.iocoder.yudao.module.bpm.dal.mysql.businessapproval;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.QueryWrapperX;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalContext;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalPolicy;
import cn.iocoder.yudao.module.bpm.controller.admin.businessapproval.vo.BusinessApprovalPolicyPageReqVO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.businessapproval.BusinessApprovalPolicyDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface BusinessApprovalPolicyMapper extends BaseMapperX<BusinessApprovalPolicyDO> {

    default PageResult<BusinessApprovalPolicyDO> selectPage(BusinessApprovalPolicyPageReqVO reqVO) {
        return selectPage(reqVO, new QueryWrapperX<BusinessApprovalPolicyDO>()
                .eqIfPresent("tenant_id", reqVO.getTenantId())
                .eqIfPresent("data_domain", reqVO.getDataDomain())
                .eqIfPresent("system_code", reqVO.getSystemCode())
                .eqIfPresent("object_type", reqVO.getObjectType())
                .eqIfPresent("action_code", reqVO.getActionCode())
                .eqIfPresent("object_state", reqVO.getObjectState())
                .eqIfPresent("policy_mode", reqVO.getPolicyMode())
                .eqIfPresent("status", reqVO.getStatus())
                .orderByDesc("id"));
    }

    default List<BusinessApprovalPolicyDO> selectPublishedByAction(BusinessApprovalContext context) {
        return selectPublishedByAction(context.getTenantId(), context.getDataDomain(), context.getSystemCode(),
                context.getObjectType(), context.getActionCode(), context.getObjectState());
    }

    default List<BusinessApprovalPolicyDO> selectPublishedByAction(Long tenantId, String dataDomain, String systemCode,
            String objectType, String actionCode, String objectState) {
        return selectList(new QueryWrapperX<BusinessApprovalPolicyDO>()
                .eq("tenant_id", tenantId)
                .eq("data_domain", dataDomain)
                .eq("system_code", systemCode)
                .eq("object_type", objectType)
                .eq("action_code", actionCode)
                .eq("object_state", objectState)
                .eq("status", BusinessApprovalPolicy.STATUS_PUBLISHED)
                .orderByDesc("id"));
    }

}
