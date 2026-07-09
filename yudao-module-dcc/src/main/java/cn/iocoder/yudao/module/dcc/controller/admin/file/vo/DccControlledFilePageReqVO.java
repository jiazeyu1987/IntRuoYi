package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.QuickFilter;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DccControlledFilePageReqVO extends PageParam {

    private Long categoryId;
    private Long directoryId;
    private Boolean includeDescendantDirectories;
    private Long requesterId;
    private String status;
    private String processType;
    private String keyword;
    private Boolean latestVersionOnly;
    private Long dccProjectCodeId;
    private String recognitionStatus;
    private Long batchRecognitionTaskId;
    private QuickFilter quickFilter;
}
