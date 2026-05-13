package cn.iocoder.yudao.module.dcc.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * DCC error codes.
 */
public interface ErrorCodeConstants {

    ErrorCode FILE_DIRECTORY_NOT_EXISTS = new ErrorCode(1_080_000_000, "受控文件目录不存在");
    ErrorCode FILE_CATEGORY_NOT_EXISTS = new ErrorCode(1_080_000_001, "受控文件类别不存在");
    ErrorCode FILE_DIRECTORY_PARENT_NOT_EXISTS = new ErrorCode(1_080_000_002, "父级目录不存在");
    ErrorCode APPROVAL_POSITION_NOT_EXISTS = new ErrorCode(1_080_000_003, "审批岗位不存在");
    ErrorCode APPROVAL_ROUTE_NOT_EXISTS = new ErrorCode(1_080_000_004, "审批路线不存在");
    ErrorCode APPROVAL_ROUTE_NODE_EMPTY = new ErrorCode(1_080_000_005, "审批路线节点不能为空");
    ErrorCode ROUTE_PREVIEW_APPROVER_NOT_FOUND = new ErrorCode(1_080_000_006, "路线预览失败，存在未分配有效审批人的节点");

}
