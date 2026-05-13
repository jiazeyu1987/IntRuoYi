package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface MesProBatchRecordExecutionErrorCodeConstants {

    ErrorCode PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS =
            new ErrorCode(1_040_750_200, "批记录执行实例不存在");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED =
            new ErrorCode(1_040_750_201, "批次号不能为空");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID =
            new ErrorCode(1_040_750_202, "当前执行状态不允许该操作");
}
