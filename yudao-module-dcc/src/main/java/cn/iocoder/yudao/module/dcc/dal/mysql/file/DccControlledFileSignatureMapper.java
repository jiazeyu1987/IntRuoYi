package cn.iocoder.yudao.module.dcc.dal.mysql.file;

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

    default PageResult<DccControlledFileSignatureDO> selectPage(DccElectronicSignaturePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<DccControlledFileSignatureDO>()
                .eqIfPresent(DccControlledFileSignatureDO::getControlledFileId, reqVO.getControlledFileId())
                .eqIfPresent(DccControlledFileSignatureDO::getActorId, reqVO.getActorId())
                .eqIfPresent(DccControlledFileSignatureDO::getActionType, reqVO.getActionType())
                .betweenIfPresent(DccControlledFileSignatureDO::getSignedAt, reqVO.getSignedAt())
                .orderByDesc(DccControlledFileSignatureDO::getSignedAt)
                .orderByDesc(DccControlledFileSignatureDO::getId));
    }
}
