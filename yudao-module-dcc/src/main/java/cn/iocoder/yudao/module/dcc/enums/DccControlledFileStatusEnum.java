package cn.iocoder.yudao.module.dcc.enums;

import cn.hutool.core.util.ArrayUtil;
import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum DccControlledFileStatusEnum implements ArrayValuable<String> {

    DRAFT("DRAFT", "草稿"),
    SUBMIT_FAILED("SUBMIT_FAILED", "提交失败"),
    APPROVING("APPROVING", "审批中"),
    REJECTED("REJECTED", "已驳回"),
    APPROVED("APPROVED", "审批通过"),
    STAMPING("STAMPING", "盖章中"),
    STAMP_FAILED("STAMP_FAILED", "盖章失败"),
    STAMPED("STAMPED", "已盖章"),
    WITHDRAWN("WITHDRAWN", "已撤回");

    public static final String[] ARRAYS = Arrays.stream(values()).map(DccControlledFileStatusEnum::getStatus).toArray(String[]::new);

    private final String status;
    private final String name;

    @Override
    public String[] array() {
        return ARRAYS;
    }

    public static DccControlledFileStatusEnum valueOfStatus(String status) {
        return ArrayUtil.firstMatch(item -> item.getStatus().equals(status), values());
    }

}
