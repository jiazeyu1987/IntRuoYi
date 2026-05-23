package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferRespVO;

public interface DccControlledFileNasTransferService {

    DccControlledFileNasTransferRespVO transfer(Long userId, DccControlledFileNasTransferReqVO reqVO);

    DccControlledFileNasTransferRespVO getTask(Long userId, Long taskId);

    void recoverInterruptedTasksOnStartup();

    void processWaitingTasks();
}
