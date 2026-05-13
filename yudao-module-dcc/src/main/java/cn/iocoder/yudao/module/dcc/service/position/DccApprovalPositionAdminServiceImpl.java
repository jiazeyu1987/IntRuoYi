package cn.iocoder.yudao.module.dcc.service.position;

import cn.iocoder.yudao.framework.common.util.collection.CollectionUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.position.vo.DccPositionAssignmentSaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccApprovalPositionDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccPositionAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccApprovalPositionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccPositionAssignmentMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_POSITION_NOT_EXISTS;

@Service
@Validated
public class DccApprovalPositionAdminServiceImpl implements DccApprovalPositionAdminService {

    @Resource
    private DccApprovalPositionMapper positionMapper;
    @Resource
    private DccPositionAssignmentMapper assignmentMapper;

    @Override
    public List<DccApprovalPositionDO> getPositionList() {
        return positionMapper.selectList();
    }

    @Override
    public List<DccPositionAssignmentDO> getAssignments(Long positionId) {
        validatePositionExists(positionId);
        return assignmentMapper.selectList(DccPositionAssignmentDO::getPositionId, positionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<DccPositionAssignmentDO> replaceAssignments(Long positionId, List<DccPositionAssignmentSaveReqVO> reqVOList) {
        validatePositionExists(positionId);
        assignmentMapper.delete(DccPositionAssignmentDO::getPositionId, positionId);
        List<DccPositionAssignmentDO> assignments = CollectionUtils.convertList(reqVOList, reqVO -> {
            DccPositionAssignmentDO assignment = BeanUtils.toBean(reqVO, DccPositionAssignmentDO.class);
            assignment.setPositionId(positionId);
            return assignment;
        });
        assignments.forEach(assignmentMapper::insert);
        return assignments;
    }

    private void validatePositionExists(Long positionId) {
        if (positionMapper.selectById(positionId) == null) {
            throw exception(APPROVAL_POSITION_NOT_EXISTS);
        }
    }
}
