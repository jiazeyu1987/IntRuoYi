package cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flow;

import lombok.Data;

@Data
public class MesProRouteProcessFlowNodeRespVO {

    private Long routeProcessId;

    private Long processId;

    private String processCode;

    private String processName;

    private Long workstationId;

    private String workstationCode;

    private String workstationName;

    private Integer sort;

    private Integer x;

    private Integer y;

    private Boolean keyFlag;

    private Boolean checkFlag;

    private String resourceStatus;

}
