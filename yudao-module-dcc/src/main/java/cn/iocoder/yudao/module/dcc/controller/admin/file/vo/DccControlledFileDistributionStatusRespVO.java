package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;

import java.util.List;

@Data
public class DccControlledFileDistributionStatusRespVO {

    private Long id;
    private Long departmentId;
    private String distributionMedium;
    private String status;
    private List<Long> recipientUserIds;
}
