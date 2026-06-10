package cn.iocoder.yudao.module.mes.enums.pro;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * MES 工艺路线用途类型枚举
 */
@Getter
@AllArgsConstructor
public enum MesProRouteUseTypeEnum {

    SCHEDULE("SCHEDULE", "排产"),
    BATCH("BATCH", "批处理");

    private final String type;
    private final String name;

    public static MesProRouteUseTypeEnum valueOfType(String type) {
        for (MesProRouteUseTypeEnum value : values()) {
            if (value.type.equalsIgnoreCase(type)) {
                return value;
            }
        }
        return null;
    }

}
