package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * DCC controlled file mapper.
 */
@Mapper
public interface DccControlledFileMapper extends BaseMapperX<DccControlledFileDO> {

    default PageResult<DccControlledFileDO> selectWorkflowPage(DccControlledFilePageReqVO reqVO) {
        return selectPage(reqVO, buildWorkflowQuery(reqVO));
    }

    default PageResult<DccControlledFileDO> selectWorkflowPage(DccControlledFilePageReqVO reqVO,
                                                               Collection<Long> visibleDirectoryIds) {
        return selectPage(reqVO, buildWorkflowQuery(reqVO).inIfPresent(DccControlledFileDO::getDirectoryId, visibleDirectoryIds));
    }

    default List<DccControlledFileDO> selectWorkflowList(DccControlledFilePageReqVO reqVO) {
        return selectList(buildWorkflowQuery(reqVO));
    }

    default List<DccControlledFileDO> selectWorkflowList(DccControlledFilePageReqVO reqVO,
                                                         Collection<Long> visibleDirectoryIds) {
        return selectList(buildWorkflowQuery(reqVO).inIfPresent(DccControlledFileDO::getDirectoryId, visibleDirectoryIds));
    }

    default List<DccControlledFileDO> selectListByMasterId(Long masterId) {
        return selectList(DccControlledFileDO::getMasterId, masterId);
    }

    default long selectCountByReferencedFileId(Long fileId) {
        if (fileId == null) {
            return 0L;
        }
        return selectCount(new LambdaQueryWrapperX<DccControlledFileDO>()
                .and(wrapper -> wrapper.eq(DccControlledFileDO::getSourceFileId, fileId)
                        .or()
                        .eq(DccControlledFileDO::getOriginalFileId, fileId)
                        .or()
                        .eq(DccControlledFileDO::getDrawingPdfFileId, fileId)
                        .or()
                        .eq(DccControlledFileDO::getTrainingRecordFileId, fileId)
                        .or()
                        .eq(DccControlledFileDO::getPublishedFileId, fileId)
                        .or()
                        .eq(DccControlledFileDO::getStampedFileId, fileId)));
    }

    private LambdaQueryWrapperX<DccControlledFileDO> buildWorkflowQuery(DccControlledFilePageReqVO reqVO) {
        return new LambdaQueryWrapperX<DccControlledFileDO>()
                .eqIfPresent(DccControlledFileDO::getCategoryId, reqVO.getCategoryId())
                .eqIfPresent(DccControlledFileDO::getDirectoryId, reqVO.getDirectoryId())
                .eqIfPresent(DccControlledFileDO::getRequesterId, reqVO.getRequesterId())
                .eqIfPresent(DccControlledFileDO::getStatus, reqVO.getStatus())
                .eqIfPresent(DccControlledFileDO::getProcessType, reqVO.getProcessType())
                .orderByDesc(DccControlledFileDO::getCreateTime)
                .orderByDesc(DccControlledFileDO::getId);
    }
}
