package cn.iocoder.yudao.module.dcc.dal.mysql.projectcode;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.assignment.DccProjectCodeAssignmentFilePageReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeAssignmentFileDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

@Mapper
public interface DccProjectCodeAssignmentFileMapper extends BaseMapperX<DccProjectCodeAssignmentFileDO> {

    default DccProjectCodeAssignmentFileDO selectByAssignmentIdAndFileId(Long assignmentId, Long controlledFileId) {
        return selectOne(new LambdaQueryWrapperX<DccProjectCodeAssignmentFileDO>()
                .eq(DccProjectCodeAssignmentFileDO::getAssignmentId, assignmentId)
                .eq(DccProjectCodeAssignmentFileDO::getControlledFileId, controlledFileId));
    }

    default List<DccProjectCodeAssignmentFileDO> selectListByAssignmentId(Long assignmentId) {
        return selectList(new LambdaQueryWrapperX<DccProjectCodeAssignmentFileDO>()
                .eq(DccProjectCodeAssignmentFileDO::getAssignmentId, assignmentId)
                .orderByAsc(DccProjectCodeAssignmentFileDO::getId));
    }

    default List<DccProjectCodeAssignmentFileDO> selectListByAssignmentIds(Collection<Long> assignmentIds) {
        return selectList(new LambdaQueryWrapperX<DccProjectCodeAssignmentFileDO>()
                .inIfPresent(DccProjectCodeAssignmentFileDO::getAssignmentId, assignmentIds));
    }

    default PageResult<DccProjectCodeAssignmentFileDO> selectPage(Long assignmentId,
                                                                  DccProjectCodeAssignmentFilePageReqVO reqVO) {
        LambdaQueryWrapperX<DccProjectCodeAssignmentFileDO> wrapper =
                new LambdaQueryWrapperX<DccProjectCodeAssignmentFileDO>()
                        .eq(DccProjectCodeAssignmentFileDO::getAssignmentId, assignmentId)
                        .eqIfPresent(DccProjectCodeAssignmentFileDO::getChanged, reqVO.getChanged())
                        .eqIfPresent(DccProjectCodeAssignmentFileDO::getCategoryIdSnapshot, reqVO.getCategoryId())
                        .eqIfPresent(DccProjectCodeAssignmentFileDO::getInitialFileTypeLevel2, reqVO.getFileTypeLevel2())
                        .eqIfPresent(DccProjectCodeAssignmentFileDO::getInitialFileTypeLevel3, reqVO.getFileTypeLevel3());
        wrapper.orderByAsc(DccProjectCodeAssignmentFileDO::getChanged)
                .orderByDesc(DccProjectCodeAssignmentFileDO::getLastChangedTime)
                .orderByAsc(DccProjectCodeAssignmentFileDO::getId);
        String keyword = StrUtil.trimToNull(reqVO.getKeyword());
        if (keyword != null) {
            wrapper.and(item -> item.like(DccProjectCodeAssignmentFileDO::getFileNameSnapshot, keyword)
                    .or()
                    .like(DccProjectCodeAssignmentFileDO::getFileNumberSnapshot, keyword));
        }
        return selectPage(reqVO, wrapper);
    }

}
