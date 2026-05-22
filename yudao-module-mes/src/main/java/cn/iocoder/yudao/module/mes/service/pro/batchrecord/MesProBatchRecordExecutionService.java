package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSaveDraftReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSubmitReqVO;

public interface MesProBatchRecordExecutionService {

    MesProBatchRecordExecutionCreateRespVO createBatchRecordExecution(MesProBatchRecordExecutionCreateReqVO reqVO);

    PageResult<MesProBatchRecordExecutionRespVO> getBatchRecordExecutionPage(MesProBatchRecordExecutionPageReqVO pageReqVO);

    MesProBatchRecordExecutionRespVO getBatchRecordExecution(Long id);

    void saveBatchRecordExecutionDraft(MesProBatchRecordExecutionSaveDraftReqVO reqVO);

    MesProBatchRecordExecutionEntryContextRespVO getEntryContext(MesProBatchRecordExecutionEntryContextReqVO reqVO);

    MesProBatchRecordExecutionOpenOrCreateByContextRespVO openOrCreateByContext(
            MesProBatchRecordExecutionOpenOrCreateByContextReqVO reqVO);

    void submitBatchRecordExecution(MesProBatchRecordExecutionSubmitReqVO reqVO);
}
