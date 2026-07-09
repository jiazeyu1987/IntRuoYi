package cn.iocoder.yudao.module.mes.dal.mysql.pro.route;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

@Mapper
public interface MesProRouteUseProcessConfigMapper extends BaseMapperX<MesProRouteUseProcessConfigDO> {

    default List<MesProRouteUseProcessConfigDO> selectListByRouteIdAndUseType(Long routeId, String useType) {
        return selectList(new LambdaQueryWrapperX<MesProRouteUseProcessConfigDO>()
                .eq(MesProRouteUseProcessConfigDO::getRouteId, routeId)
                .eq(MesProRouteUseProcessConfigDO::getUseType, useType)
                .orderByAsc(MesProRouteUseProcessConfigDO::getRouteProcessId));
    }

    default MesProRouteUseProcessConfigDO selectByRouteProcessIdAndUseType(Long routeProcessId, String useType) {
        return selectOne(MesProRouteUseProcessConfigDO::getRouteProcessId, routeProcessId,
                MesProRouteUseProcessConfigDO::getUseType, useType);
    }

    default List<MesProRouteUseProcessConfigDO> selectListByRouteProcessIdsAndUseType(
            Collection<Long> routeProcessIds, String useType) {
        return selectList(new LambdaQueryWrapperX<MesProRouteUseProcessConfigDO>()
                .in(MesProRouteUseProcessConfigDO::getRouteProcessId, routeProcessIds)
                .eq(MesProRouteUseProcessConfigDO::getUseType, useType)
                .orderByAsc(MesProRouteUseProcessConfigDO::getRouteProcessId));
    }

    default Long countByBatchRecordReportId(String batchRecordReportId) {
        return selectCount(MesProRouteUseProcessConfigDO::getBatchRecordReportId, batchRecordReportId);
    }

    @Update({
            "<script>",
            "UPDATE mes_pro_route_use_process_config ",
            "SET batch_record_report_id = NULL, update_time = NOW() ",
            "WHERE deleted = FALSE AND batch_record_report_id IN ",
            "<foreach collection='batchRecordReportIds' item='reportId' open='(' separator=',' close=')'>#{reportId}</foreach>",
            "</script>"
    })
    int unbindBatchRecordReportIds(@Param("batchRecordReportIds") Collection<String> batchRecordReportIds);

}
