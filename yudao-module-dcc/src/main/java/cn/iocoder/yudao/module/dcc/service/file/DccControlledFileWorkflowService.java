package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileWithdrawReqVO;

public interface DccControlledFileWorkflowService {

    Long submitControlledFile(Long userId, DccControlledFileSubmitReqVO reqVO);

    PageResult<DccControlledFileRespVO> getControlledFilePage(Long userId, DccControlledFilePageReqVO reqVO);

    DccControlledFileRespVO getControlledFile(Long id);

    void withdrawControlledFile(Long userId, Long id, DccControlledFileWithdrawReqVO reqVO);
}
