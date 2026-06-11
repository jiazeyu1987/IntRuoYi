package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
public class MesProEdhrWorkTaskRespVO {

    private Long id;

    private String taskCode;

    private String taskType;

    private Long batchExecutionId;

    private Long batchTaskId;

    private Long executionId;

    private Long workOrderId;

    private String workOrderCode;

    private String batchCode;

    private Long routeProcessId;

    private String processName;

    private Long assigneeUserId;

    private Long sourceUserId;

    private String status;

    private LocalDateTime dueTime;

    private LocalDateTime completedAt;

    private String actionUrl;

    private String remark;

    private LocalDateTime createTime;
}
