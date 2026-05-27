package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignaturePageReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DccControlledFileSignatureMapper extends BaseMapperX<DccControlledFileSignatureDO> {

    default List<DccControlledFileSignatureDO> selectListByControlledFileId(Long controlledFileId) {
        return selectList(DccControlledFileSignatureDO::getControlledFileId, controlledFileId);
    }

    default DccControlledFileSignatureDO selectActionSignature(Long controlledFileId, String taskId,
                                                               Long actorId, String actionType) {
        return selectOne(new LambdaQueryWrapperX<DccControlledFileSignatureDO>()
                .eq(DccControlledFileSignatureDO::getControlledFileId, controlledFileId)
                .eq(DccControlledFileSignatureDO::getTaskId, taskId)
                .eq(DccControlledFileSignatureDO::getActorId, actorId)
                .eq(DccControlledFileSignatureDO::getActionType, actionType));
    }

    default PageResult<DccControlledFileSignatureDO> selectPage(DccElectronicSignaturePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<DccControlledFileSignatureDO>()
                .eqIfPresent(DccControlledFileSignatureDO::getControlledFileId, reqVO.getControlledFileId())
                .inIfPresent(DccControlledFileSignatureDO::getControlledFileId, reqVO.getControlledFileIds())
                .eqIfPresent(DccControlledFileSignatureDO::getRevisionId, reqVO.getRevisionId())
                .eqIfPresent(DccControlledFileSignatureDO::getVersionNo, reqVO.getVersionNo())
                .eqIfPresent(DccControlledFileSignatureDO::getActorId, reqVO.getSignerUserId())
                .eqIfPresent(DccControlledFileSignatureDO::getActionType, reqVO.getPersistentActionType())
                .eqIfPresent(DccControlledFileSignatureDO::getMeaningCode, reqVO.getMeaningCode())
                .eqIfPresent(DccControlledFileSignatureDO::getControlledCopyHashStatus, reqVO.getControlledCopyHashStatus())
                .eqIfPresent(DccControlledFileSignatureDO::getEvidenceStatus, reqVO.getEvidenceStatus())
                .betweenIfPresent(DccControlledFileSignatureDO::getSignedAt, reqVO.getSignedAt())
                .likeRight(StrUtil.isNotBlank(reqVO.getEvidenceHashShort()),
                        DccControlledFileSignatureDO::getEvidenceHash, StrUtil.trim(reqVO.getEvidenceHashShort()))
                .orderByDesc(DccControlledFileSignatureDO::getSignedAt)
                .orderByDesc(DccControlledFileSignatureDO::getId));
    }
}
