package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplatePageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordTemplateDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MesProBatchRecordTemplateMapper extends BaseMapperX<MesProBatchRecordTemplateDO> {

    default PageResult<MesProBatchRecordTemplateDO> selectPage(MesProBatchRecordTemplatePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MesProBatchRecordTemplateDO>()
                .likeIfPresent(MesProBatchRecordTemplateDO::getTemplateCode, reqVO.getTemplateCode())
                .likeIfPresent(MesProBatchRecordTemplateDO::getTemplateName, reqVO.getTemplateName())
                .likeIfPresent(MesProBatchRecordTemplateDO::getTableTitle, reqVO.getTableTitle())
                .eqIfPresent(MesProBatchRecordTemplateDO::getStatus, reqVO.getStatus())
                .eqIfPresent(MesProBatchRecordTemplateDO::getProcessId, reqVO.getProcessId())
                .eqIfPresent(MesProBatchRecordTemplateDO::getImportId, reqVO.getImportId())
                .orderByDesc(MesProBatchRecordTemplateDO::getId));
    }

    default MesProBatchRecordTemplateDO selectByTemplateCode(String templateCode) {
        return selectOne(MesProBatchRecordTemplateDO::getTemplateCode, templateCode);
    }
}
