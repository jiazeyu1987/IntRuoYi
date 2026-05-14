package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface MesProBatchRecordReportErrorCodeConstants {

    ErrorCode PRO_BATCH_RECORD_REPORT_NOT_EXISTS = new ErrorCode(1_040_509_000, "电子批记录生成报表不存在");
    ErrorCode PRO_BATCH_RECORD_REPORT_FILE_EMPTY = new ErrorCode(1_040_509_001, "电子批记录导入文件不能为空");
    ErrorCode PRO_BATCH_RECORD_REPORT_FILE_EXTENSION_INVALID = new ErrorCode(1_040_509_002, "电子批记录仅支持导入 .doc 文件");
    ErrorCode PRO_BATCH_RECORD_REPORT_FILE_NAME_INVALID = new ErrorCode(1_040_509_003, "电子批记录导入文件名不符合当前试点样本要求：{}");
    ErrorCode PRO_BATCH_RECORD_REPORT_PARSE_FAILED = new ErrorCode(1_040_509_004, "电子批记录 Word 解析失败：{}");
    ErrorCode PRO_BATCH_RECORD_REPORT_TABLE_COUNT_INVALID = new ErrorCode(1_040_509_005, "电子批记录试点样本应解析出 10 个顶层表，当前为：{}");
    ErrorCode PRO_BATCH_RECORD_REPORT_LINKED_REPORT_MISSING = new ErrorCode(1_040_509_006, "电子批记录绑定的积木报表不存在：{}");
}
