package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProBatchRecordReportMapper extends BaseMapperX<MesProBatchRecordReportDO> {

    default MesProBatchRecordReportDO selectBySampleKeyAndRouteKeyAndSourceTableIndex(
            String sampleKey, String routeKey, Integer sourceTableIndex) {
        return selectOne(new LambdaQueryWrapperX<MesProBatchRecordReportDO>()
                .eq(MesProBatchRecordReportDO::getSampleKey, sampleKey)
                .eq(MesProBatchRecordReportDO::getRouteKey, routeKey)
                .eq(MesProBatchRecordReportDO::getSourceTableIndex, sourceTableIndex)
                .orderByDesc(MesProBatchRecordReportDO::getId));
    }

    default MesProBatchRecordReportDO selectByReportId(String reportId) {
        return selectOne(MesProBatchRecordReportDO::getReportId, reportId);
    }

    default List<MesProBatchRecordReportDO> selectListBySampleKeyAndRouteKey(String sampleKey, String routeKey) {
        return selectList(new LambdaQueryWrapperX<MesProBatchRecordReportDO>()
                .eq(MesProBatchRecordReportDO::getSampleKey, sampleKey)
                .eq(MesProBatchRecordReportDO::getRouteKey, routeKey)
                .orderByAsc(MesProBatchRecordReportDO::getSourceTableIndex));
    }

    @Delete("DELETE FROM mes_pro_batch_record_report WHERE report_id = #{reportId}")
    int deleteHardByReportId(String reportId);

    @Delete("DELETE FROM mes_pro_batch_record_report WHERE report_category_id = #{reportCategoryId}")
    int deleteHardByReportCategoryId(String reportCategoryId);
}
