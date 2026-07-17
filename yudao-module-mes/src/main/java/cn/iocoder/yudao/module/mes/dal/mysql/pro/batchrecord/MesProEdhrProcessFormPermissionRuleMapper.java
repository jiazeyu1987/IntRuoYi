package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrProcessFormPermissionRuleDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MesProEdhrProcessFormPermissionRuleMapper
        extends BaseMapperX<MesProEdhrProcessFormPermissionRuleDO> {

    Long FORM_LEVEL_ROUTE_PROCESS_ID = 0L;
    List<String> PROCESS_FORM_FILL_RULE_TYPES = List.of("FILL", "EQUIPMENT_FILL", "QUALITY_FILL");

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

    default List<MesProEdhrProcessFormPermissionRuleDO> selectEnabledFillRules(Long routeProcessId,
                                                                               String batchRecordReportId) {
        return selectList(new LambdaQueryWrapperX<MesProEdhrProcessFormPermissionRuleDO>()
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRouteProcessId, routeProcessId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordReportId, batchRecordReportId)
                .in(MesProEdhrProcessFormPermissionRuleDO::getRuleType, PROCESS_FORM_FILL_RULE_TYPES)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getEnabled, true)
                .orderByAsc(MesProEdhrProcessFormPermissionRuleDO::getRuleType)
                .orderByDesc(MesProEdhrProcessFormPermissionRuleDO::getId));
    }

    default List<MesProEdhrProcessFormPermissionRuleDO> selectEnabledFillRules(Long routeProcessId,
                                                                               String batchRecordReportId,
                                                                               Long batchRecordVersionId) {
        if (batchRecordVersionId == null) {
            return selectEnabledFillRules(routeProcessId, batchRecordReportId);
        }
        return selectList(new LambdaQueryWrapperX<MesProEdhrProcessFormPermissionRuleDO>()
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRouteProcessId, routeProcessId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordReportId, batchRecordReportId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordVersionId, batchRecordVersionId)
                .in(MesProEdhrProcessFormPermissionRuleDO::getRuleType, PROCESS_FORM_FILL_RULE_TYPES)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getEnabled, true)
                .orderByAsc(MesProEdhrProcessFormPermissionRuleDO::getRuleType)
                .orderByDesc(MesProEdhrProcessFormPermissionRuleDO::getId));
    }

    default MesProEdhrProcessFormPermissionRuleDO selectEnabledFillRuleForRouteOrReport(
            Long routeProcessId, String batchRecordReportId) {
        MesProEdhrProcessFormPermissionRuleDO routeRule =
                selectEnabledFillRule(routeProcessId, batchRecordReportId);
        return routeRule == null
                ? selectEnabledFillRule(FORM_LEVEL_ROUTE_PROCESS_ID, batchRecordReportId)
                : routeRule;
    }

    default List<MesProEdhrProcessFormPermissionRuleDO> selectEnabledFillRulesForRouteOrReport(
            Long routeProcessId, String batchRecordReportId) {
        List<MesProEdhrProcessFormPermissionRuleDO> routeRules =
                selectEnabledFillRules(routeProcessId, batchRecordReportId);
        return routeRules.isEmpty()
                ? selectEnabledFillRules(FORM_LEVEL_ROUTE_PROCESS_ID, batchRecordReportId)
                : routeRules;
    }

    default List<MesProEdhrProcessFormPermissionRuleDO> selectEnabledFillRulesForRouteOrReport(
            Long routeProcessId, String batchRecordReportId, Long batchRecordVersionId) {
        List<MesProEdhrProcessFormPermissionRuleDO> routeRules =
                selectEnabledFillRules(routeProcessId, batchRecordReportId, batchRecordVersionId);
        return routeRules.isEmpty()
                ? selectEnabledFillRules(FORM_LEVEL_ROUTE_PROCESS_ID, batchRecordReportId, batchRecordVersionId)
                : routeRules;
    }

    default List<MesProEdhrProcessFormPermissionRuleDO> selectEnabledFillRulesByReportId(
            String batchRecordReportId) {
        return selectList(new LambdaQueryWrapperX<MesProEdhrProcessFormPermissionRuleDO>()
                .eq(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordReportId, batchRecordReportId)
                .eq(MesProEdhrProcessFormPermissionRuleDO::getRuleType, "FILL")
                .eq(MesProEdhrProcessFormPermissionRuleDO::getEnabled, true)
                .orderByAsc(MesProEdhrProcessFormPermissionRuleDO::getRouteProcessId)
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

    @Delete("""
            DELETE FROM mes_pro_edhr_process_form_permission_rule
            WHERE route_process_id = #{routeProcessId}
              AND batch_record_report_id = #{batchRecordReportId}
            """)
    int physicalDeleteByRouteProcessAndReport(@Param("routeProcessId") Long routeProcessId,
                                              @Param("batchRecordReportId") String batchRecordReportId);

    default Long countByBatchRecordVersionId(Long batchRecordVersionId) {
        return selectCount(MesProEdhrProcessFormPermissionRuleDO::getBatchRecordVersionId, batchRecordVersionId);
    }
}
