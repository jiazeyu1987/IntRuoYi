package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface MesProEdhrValidationErrorCodeConstants {

    ErrorCode PRO_EDHR_VALIDATION_PACKAGE_NOT_EXISTS =
            new ErrorCode(1_040_750_800, "eDHR 验证包不存在");
    ErrorCode PRO_EDHR_VALIDATION_PACKAGE_CREATE_FAILED =
            new ErrorCode(1_040_750_801, "eDHR 验证包初始化失败，未生成完整条目和追溯关系");
    ErrorCode PRO_EDHR_VALIDATION_ITEM_NOT_EXISTS =
            new ErrorCode(1_040_750_802, "eDHR 验证条目不存在");
    ErrorCode PRO_EDHR_VALIDATION_ITEM_TYPE_INVALID =
            new ErrorCode(1_040_750_803, "eDHR 验证条目类型无效");
    ErrorCode PRO_EDHR_VALIDATION_TRACE_LINK_INVALID =
            new ErrorCode(1_040_750_804, "eDHR 追溯关系无效");
    ErrorCode PRO_EDHR_VALIDATION_TRACE_GATE_BLOCKED =
            new ErrorCode(1_040_750_805, "eDHR 追溯矩阵未完整，OQ Ready 不能放行");
}
