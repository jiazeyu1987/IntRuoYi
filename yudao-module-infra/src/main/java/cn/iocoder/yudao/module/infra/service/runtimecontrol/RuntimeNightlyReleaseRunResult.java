package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import lombok.Data;

import java.util.Map;

@Data
public class RuntimeNightlyReleaseRunResult {

    private String status;
    private String releaseTag;
    private Map<String, String> operationIds;
    private String summary;
    private String failureReason;
}
