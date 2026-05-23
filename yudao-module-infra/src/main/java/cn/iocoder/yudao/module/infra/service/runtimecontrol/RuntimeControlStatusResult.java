package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuntimeControlStatusResult {

    private String status;
    private String httpStatus;
    private String runtimeState;
    private String blockedReason;

    public static RuntimeControlStatusResult running(String httpStatus, String runtimeState) {
        return new RuntimeControlStatusResult("running", httpStatus, runtimeState, null);
    }

    public static RuntimeControlStatusResult error(String message) {
        return new RuntimeControlStatusResult("error", "ERROR", "unknown", message);
    }
}
