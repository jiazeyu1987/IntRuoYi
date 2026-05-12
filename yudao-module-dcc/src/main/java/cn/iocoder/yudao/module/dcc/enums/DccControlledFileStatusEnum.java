package cn.iocoder.yudao.module.dcc.enums;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum DccControlledFileStatusEnum implements ArrayValuable<Integer> {

    DRAFT(0, "草稿"),
    SUBMITTED(1, "已提交"),
    APPROVING(2, "审批中"),
    PUBLISHED(3, "已发布"),
    REJECTED(4, "已驳回"),
    ARCHIVED(5, "已归档");

    public static final Integer[] ARRAYS = Arrays.stream(values()).map(DccControlledFileStatusEnum::getStatus).toArray(Integer[]::new);

    private final Integer status;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
