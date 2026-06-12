package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface MesProEdhrWorkTaskErrorCodeConstants {

    ErrorCode PRO_EDHR_WORK_TASK_NOT_EXISTS =
            new ErrorCode(1_040_751_400, "eDHR 工作任务不存在");
    ErrorCode PRO_EDHR_WORK_TASK_ASSIGNEE_MISMATCH =
            new ErrorCode(1_040_751_401, "当前用户不是该 eDHR 工作任务责任人");
    ErrorCode PRO_EDHR_WORK_TASK_STATUS_INVALID =
            new ErrorCode(1_040_751_402, "当前 eDHR 工作任务状态不允许该操作");
    ErrorCode PRO_EDHR_WORK_TASK_ASSIGNMENT_RULE_MISSING =
            new ErrorCode(1_040_751_403, "eDHR 工序缺少任务分配规则");
    ErrorCode PRO_EDHR_WORK_TASK_REVIEW_USER_MISSING =
            new ErrorCode(1_040_751_404, "eDHR 填写任务缺少审核人配置");
    ErrorCode PRO_EDHR_WORK_TASK_REVIEW_CONTEXT_INVALID =
            new ErrorCode(1_040_751_405, "eDHR 审核任务签字格上下文无效：{}");
}
