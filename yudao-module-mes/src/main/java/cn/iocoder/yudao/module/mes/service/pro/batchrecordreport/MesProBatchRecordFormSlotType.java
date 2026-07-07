package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;

import java.util.Arrays;

public enum MesProBatchRecordFormSlotType {

    MAIN("MAIN"),
    LOSS_REPORT("LOSS_REPORT"),
    PROCESS_INSPECTION("PROCESS_INSPECTION"),
    PARAMETER_RECORD("PARAMETER_RECORD");

    private final String type;

    MesProBatchRecordFormSlotType(String type) {
        this.type = type;
    }

    public String getType() {
        return type;
    }

    public static String normalize(String value) {
        String trimmed = StrUtil.trim(value);
        if (StrUtil.isBlank(trimmed)) {
            return MAIN.type;
        }
        return Arrays.stream(values())
                .filter(slotType -> StrUtil.equalsIgnoreCase(slotType.type, trimmed))
                .findFirst()
                .map(MesProBatchRecordFormSlotType::getType)
                .orElse(null);
    }

    public static boolean isExtraSlot(String value) {
        String normalized = normalize(value);
        return normalized != null && !MAIN.type.equals(normalized);
    }

}
