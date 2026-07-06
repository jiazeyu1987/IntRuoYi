package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrProcessFormPermissionRuleDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProEdhrProcessFormPermissionRuleMapper
        extends BaseMapperX<MesProEdhrProcessFormPermissionRuleDO> {

    default List<MesProEdhrProcessFormPermissionRuleDO> selectListByRouteProcessAndReport(
            Long routeProcessId, String batchRecordReportId) {
        return selectList(new LambdaQueryWrapperX<MesProEdhrProcessFormPermissionRuleDO>()
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRouteProcessId, routeProcessId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordReportId, batchRecordReportId)
                .orderByAsc(MesProEdhrProcessFormPermissionRuleDO::getRuleType)
                .orderByAsc(MesProEdhrProcessFormPermissionRuleDO::getSignatureCellKey)
                .orderByAsc(MesProEdhrProcessFormPermissionRuleDO::getId));
    }

    default MesProEdhrProcessFormPermissionRuleDO selectEnabledFillRule(Long routeProcessId,
                                                                        String batchRecordReportId) {
        return selectOne(new LambdaQueryWrapperX<MesProEdhrProcessFormPermissionRuleDO>()
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRouteProcessId, routeProcessId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordReportId, batchRecordReportId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRuleType, "FILL")
                .eq(MesProEdhrProcessFormPermissionRuleDO::getEnabled, true)
                .orderByDesc(MesProEdhrProcessFormPermissionRuleDO::getId));
    }

    default MesProEdhrProcessFormPermissionRuleDO selectEnabledSignatureRule(Long routeProcessId,
                                                                             String batchRecordReportId,
                                                                             String signatureCellKey) {
        return selectOne(new LambdaQueryWrapperX<MesProEdhrProcessFormPermissionRuleDO>()
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRouteProcessId, routeProcessId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordReportId, batchRecordReportId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRuleType, "SIGNATURE")
                .eq(MesProEdhrProcessFormPermissionRuleDO::getSignatureCellKey, signatureCellKey)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getEnabled, true)
                .orderByDesc(MesProEdhrProcessFormPermissionRuleDO::getId));
    }

    default void deleteByRouteProcessAndReport(Long routeProcessId, String batchRecordReportId) {
        delete(new LambdaQueryWrapperX<MesProEdhrProcessFormPermissionRuleDO>()
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRouteProcessId, routeProcessId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordReportId, batchRecordReportId));
    }
}
