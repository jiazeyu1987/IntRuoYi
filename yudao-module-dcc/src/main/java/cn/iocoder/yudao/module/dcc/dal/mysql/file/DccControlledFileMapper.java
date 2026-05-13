package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;

/**
 * DCC controlled file mapper.
 */
@Mapper
public interface DccControlledFileMapper extends BaseMapperX<DccControlledFileDO> {

    default PageResult<DccControlledFileDO> selectWorkflowPage(DccControlledFilePageReqVO reqVO) {
        LambdaQueryWrapperX<DccControlledFileDO> query = new LambdaQueryWrapperX<DccControlledFileDO>()
                .eqIfPresent(DccControlledFileDO::getCategoryId, reqVO.getCategoryId())
                .eqIfPresent(DccControlledFileDO::getDirectoryId, reqVO.getDirectoryId())
                .eqIfPresent(DccControlledFileDO::getRequesterId, reqVO.getRequesterId())
                .eqIfPresent(DccControlledFileDO::getStatus, reqVO.getStatus())
                .orderByDesc(DccControlledFileDO::getCreateTime)
                .orderByDesc(DccControlledFileDO::getId);
        return selectPage(reqVO, query);
    }

    default PageResult<DccControlledFileDO> selectWorkflowPage(DccControlledFilePageReqVO reqVO,
                                                               Collection<Long> visibleDirectoryIds) {
        LambdaQueryWrapperX<DccControlledFileDO> query = new LambdaQueryWrapperX<DccControlledFileDO>()
                .eqIfPresent(DccControlledFileDO::getCategoryId, reqVO.getCategoryId())
                .eqIfPresent(DccControlledFileDO::getDirectoryId, reqVO.getDirectoryId())
                .inIfPresent(DccControlledFileDO::getDirectoryId, visibleDirectoryIds)
                .eqIfPresent(DccControlledFileDO::getRequesterId, reqVO.getRequesterId())
                .eqIfPresent(DccControlledFileDO::getStatus, reqVO.getStatus())
                .orderByDesc(DccControlledFileDO::getCreateTime)
                .orderByDesc(DccControlledFileDO::getId);
        return selectPage(reqVO, query);
    }
}
