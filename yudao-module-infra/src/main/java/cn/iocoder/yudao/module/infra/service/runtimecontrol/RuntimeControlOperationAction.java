package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlActionReqVO;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Getter
public enum RuntimeControlOperationAction {

    PUBLISH_TEST("publish-test", "发布测试服", "test", false,
            "script/deploy/publish-int-ruoyi-to-test.ps1",
            reqVO -> List.of()),

    PROMOTE_PROD("promote-prod", "提升正式服", "prod", true,
            "script/deploy/promote-int-ruoyi-test-to-prod.ps1",
            reqVO -> List.of()),

    BACKUP_NOW("backup-now", "立即备份", "prod", true,
            "script/backup-ops/scripts/backup-ops.ps1",
            reqVO -> backupArguments("backup-now", reqVO)),

    ROLLBACK_APP("rollback-app", "回滚版本", "prod", true,
            "script/backup-ops/scripts/backup-ops.ps1",
            reqVO -> backupArguments("rollback-app", reqVO)),

    RESTORE_DATA("restore-data", "恢复数据", "prod", true,
            "script/backup-ops/scripts/backup-ops.ps1",
            reqVO -> backupArguments("restore-data", reqVO));

    private final String action;
    private final String label;
    private final String environment;
    private final boolean prodConfirmRequired;
    private final String scriptPath;
    private final Function<RuntimeControlActionReqVO, List<String>> argumentsBuilder;

    RuntimeControlOperationAction(String action, String label, String environment, boolean prodConfirmRequired,
                                  String scriptPath,
                                  Function<RuntimeControlActionReqVO, List<String>> argumentsBuilder) {
        this.action = action;
        this.label = label;
        this.environment = environment;
        this.prodConfirmRequired = prodConfirmRequired;
        this.scriptPath = scriptPath;
        this.argumentsBuilder = argumentsBuilder;
    }

    public static RuntimeControlOperationAction fromAction(String action) {
        for (RuntimeControlOperationAction value : values()) {
            if (value.action.equals(action)) {
                return value;
            }
        }
        return null;
    }

    public List<String> buildArguments(RuntimeControlActionReqVO reqVO, String operatorName) {
        List<String> args = new ArrayList<>(argumentsBuilder.apply(reqVO));
        if (this == BACKUP_NOW || this == ROLLBACK_APP || this == RESTORE_DATA) {
            args.add("-OperatorName");
            args.add(StrUtil.blankToDefault(operatorName, "unknown"));
        }
        return args;
    }

    public Map<String, String> safeParameters(RuntimeControlActionReqVO reqVO) {
        return switch (this) {
            case ROLLBACK_APP -> Map.of("selectedImageTag", StrUtil.blankToDefault(reqVO.getSelectedImageTag(), ""));
            case RESTORE_DATA -> Map.of("selectedBackupId", StrUtil.blankToDefault(reqVO.getSelectedBackupId(), ""));
            default -> Map.of();
        };
    }

    public boolean requiresSelectedImageTag() {
        return this == ROLLBACK_APP;
    }

    public boolean requiresSelectedBackupId() {
        return this == RESTORE_DATA;
    }

    private static List<String> backupArguments(String mode, RuntimeControlActionReqVO reqVO) {
        List<String> args = new ArrayList<>();
        args.add("-Mode");
        args.add(mode);
        args.add("-NonInteractive");
        if ("rollback-app".equals(mode)) {
            args.add("-SelectedImageTag");
            args.add(StrUtil.blankToDefault(reqVO.getSelectedImageTag(), ""));
        }
        if ("restore-data".equals(mode)) {
            args.add("-SelectedBackupId");
            args.add(StrUtil.blankToDefault(reqVO.getSelectedBackupId(), ""));
        }
        return args;
    }
}
