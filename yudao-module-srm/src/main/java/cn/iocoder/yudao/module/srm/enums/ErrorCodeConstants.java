package cn.iocoder.yudao.module.srm.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * SRM 错误码枚举类。
 *
 * <p>SRM 模块使用 1-090-000-000 段。</p>
 */
public interface ErrorCodeConstants {

    // ========== SRM 基础配置-编码规则（1-090-100-000） ==========
    ErrorCode CODE_RULE_NOT_EXISTS = new ErrorCode(1_090_100_000, "编码规则不存在");
    ErrorCode CODE_RULE_RULE_CODE_DUPLICATE = new ErrorCode(1_090_100_001, "规则编码已存在");
    ErrorCode CODE_RULE_TARGET_FORM_DUPLICATE = new ErrorCode(1_090_100_002, "目标表单已存在编码规则");
    ErrorCode CODE_RULE_TARGET_FORM_NOT_EXISTS = new ErrorCode(1_090_100_003, "目标表单 {} 的编码规则不存在");
    ErrorCode CODE_RULE_DISABLED = new ErrorCode(1_090_100_004, "目标表单 {} 的编码规则已禁用");
    ErrorCode CODE_RULE_SERIAL_CONFIG_INVALID = new ErrorCode(1_090_100_005, "编码规则流水配置无效：{}");
    ErrorCode CODE_RULE_DATE_PATTERN_INVALID = new ErrorCode(1_090_100_006, "编码规则日期格式无效：{}");
    ErrorCode CODE_RULE_SERIAL_EXCEED_MAX = new ErrorCode(1_090_100_007, "编码规则最大流水已用尽");
    ErrorCode CODE_RULE_TARGET_FORM_INVALID = new ErrorCode(1_090_100_008, "目标表单不在 SRM D7-1 编码范围内：{}");

}
