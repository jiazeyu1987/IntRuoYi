package cn.iocoder.yudao.module.mes.enums.pro;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MesProScheduleDailyCompareStatusEnum {

    NORMAL(0),
    EARLY(1),
    LAGGING(2);

    private final Integer status;

}
