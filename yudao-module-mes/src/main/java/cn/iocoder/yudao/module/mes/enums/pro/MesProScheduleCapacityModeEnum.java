package cn.iocoder.yudao.module.mes.enums.pro;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MesProScheduleCapacityModeEnum {

    FINITE_HOURLY("FINITE_HOURLY"),
    INFINITE_FORMULA("INFINITE_FORMULA");

    private final String mode;

}
