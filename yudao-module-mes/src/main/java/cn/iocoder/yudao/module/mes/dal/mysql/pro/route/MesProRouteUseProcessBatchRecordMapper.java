package cn.iocoder.yudao.module.mes.dal.mysql.pro.route;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessBatchRecordDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface MesProRouteUseProcessBatchRecordMapper
        extends BaseMapperX<MesProRouteUseProcessBatchRecordDO> {

    default List<MesProRouteUseProcessBatchRecordDO> selectListByRouteIdAndUseType(Long routeId, String useType) {
        return selectList(new LambdaQueryWrapperX<MesProRouteUseProcessBatchRecordDO>()
                .eq(MesProRouteUseProcessBatchRecordDO::getRouteId, routeId)
                .eq(MesProRouteUseProcessBatchRecordDO::getUseType, useType)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getRouteProcessId)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getReportSort)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getId));
    }

    default List<MesProRouteUseProcessBatchRecordDO> selectListByRouteProcessIdsAndUseType(
            Collection<Long> routeProcessIds, String useType) {
        if (routeProcessIds == null || routeProcessIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<MesProRouteUseProcessBatchRecordDO>()
                .in(MesProRouteUseProcessBatchRecordDO::getRouteProcessId, routeProcessIds)
                .eq(MesProRouteUseProcessBatchRecordDO::getUseType, useType)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getRouteProcessId)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getReportSort)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getId));
    }

    default Long countByBatchRecordReportId(String batchRecordReportId) {
        return selectCount(MesProRouteUseProcessBatchRecordDO::getBatchRecordReportId, batchRecordReportId);
    }

    default Long countByBatchRecordVersionId(Long batchRecordVersionId) {
        return selectCount(MesProRouteUseProcessBatchRecordDO::getBatchRecordVersionId, batchRecordVersionId);
    }

    default List<MesProRouteUseProcessBatchRecordDO> selectListByBatchRecordVersionId(Long batchRecordVersionId) {
        return selectList(new LambdaQueryWrapperX<MesProRouteUseProcessBatchRecordDO>()
                .eq(MesProRouteUseProcessBatchRecordDO::getBatchRecordVersionId, batchRecordVersionId)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getRouteProcessId)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getReportSort)
                .orderByAsc(MesProRouteUseProcessBatchRecordDO::getId));
    }

    @Delete("DELETE FROM mes_pro_route_use_process_batch_record "
            + "WHERE route_process_id = #{routeProcessId} AND use_type = #{useType}")
    int deleteByRouteProcessIdAndUseType(@Param("routeProcessId") Long routeProcessId,
                                         @Param("useType") String useType);

    @Delete({
            "<script>",
            "DELETE FROM mes_pro_route_use_process_batch_record ",
            "WHERE deleted = FALSE AND batch_record_report_id IN ",
            "<foreach collection='batchRecordReportIds' item='reportId' open='(' separator=',' close=')'>#{reportId}</foreach>",
            "</script>"
    })
    int deleteByBatchRecordReportIds(@Param("batchRecordReportIds") Collection<String> batchRecordReportIds);

}
