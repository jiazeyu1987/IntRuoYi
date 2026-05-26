package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface MesProBatchRecordExecutionErrorCodeConstants {

    ErrorCode PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS =
            new ErrorCode(1_040_750_200, "批记录执行实例不存在");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED =
            new ErrorCode(1_040_750_201, "批次号不能为空");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID =
            new ErrorCode(1_040_750_202, "当前执行状态不允许该操作");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_ROUTE_PROCESS_NOT_EXISTS =
            new ErrorCode(1_040_750_203, "执行上下文对应的工艺路线工序不存在");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_DEFAULT_REPORT_REQUIRED =
            new ErrorCode(1_040_750_204, "当前工艺路线工序未配置默认批记录报表");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_TEMPLATE_NOT_EXISTS =
            new ErrorCode(1_040_750_205, "当前工序未配置可用的批记录模板");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_SIGNATURE_NOT_AUTHORIZED =
            new ErrorCode(1_040_750_206, "当前用户未开通电子签名授权");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PASSWORD_INVALID =
            new ErrorCode(1_040_750_207, "当前密码校验失败");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED =
            new ErrorCode(1_040_750_208, "执行签名记录保存失败");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_SNAPSHOT_SOURCE_UNAVAILABLE =
            new ErrorCode(1_040_750_209, "默认批记录报表缺少可用的运行态快照来源");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_PROCESS_DEFINITION_NOT_EXISTS =
            new ErrorCode(1_040_750_220, "eDHR 审批流程定义不存在或未启用");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_SNAPSHOT_MISSING =
            new ErrorCode(1_040_750_221, "eDHR 审批快照缺失");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_SNAPSHOT_INVALID =
            new ErrorCode(1_040_750_222, "eDHR 审批快照无效");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_TASK_NOT_EXISTS =
            new ErrorCode(1_040_750_223, "eDHR 审批任务不存在或已处理");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_TASK_CONTEXT_INVALID =
            new ErrorCode(1_040_750_224, "BPM 任务与 eDHR 执行记录不匹配");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_NOT_ALLOWED =
            new ErrorCode(1_040_750_225, "当前用户无权审批该 eDHR 任务");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_REASON_REQUIRED =
            new ErrorCode(1_040_750_226, "驳回原因不能为空");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_ALREADY_CLOSED =
            new ErrorCode(1_040_750_227, "eDHR 记录已关闭，不允许该操作");
    ErrorCode PRO_BATCH_RECORD_EXECUTION_APPROVAL_CONTEXT_MISSING =
            new ErrorCode(1_040_750_228, "eDHR 审批业务上下文缺失");
}
