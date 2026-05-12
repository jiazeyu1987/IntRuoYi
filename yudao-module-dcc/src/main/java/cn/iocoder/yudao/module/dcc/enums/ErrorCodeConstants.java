package cn.iocoder.yudao.module.dcc.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * DCC error codes.
 */
public interface ErrorCodeConstants {

    ErrorCode FILE_DIRECTORY_NOT_EXISTS = new ErrorCode(1_080_000_000, "受控文件目录不存在");
    ErrorCode FILE_CATEGORY_NOT_EXISTS = new ErrorCode(1_080_000_001, "受控文件类别不存在");

}
