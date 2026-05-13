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
    ErrorCode FILE_CATEGORY_DIRECTORY_BINDING_NOT_EXISTS = new ErrorCode(1_080_000_007, "文件类别未绑定目录");
    ErrorCode CONTROLLED_FILE_ROUTE_NOT_CONFIGURED = new ErrorCode(1_080_000_008, "受控文件未配置激活审批路线");
    ErrorCode CONTROLLED_FILE_NOT_EXISTS = new ErrorCode(1_080_000_009, "受控文件不存在");
    ErrorCode CONTROLLED_FILE_WITHDRAW_NOT_ALLOWED = new ErrorCode(1_080_000_010, "当前受控文件不允许撤回");
    ErrorCode CONTROLLED_FILE_CATEGORY_DISABLED = new ErrorCode(1_080_000_011, "受控文件类别已停用");
    ErrorCode CONTROLLED_FILE_ACCESS_DENIED = new ErrorCode(1_080_000_012, "当前用户无权访问该受控文件");
    ErrorCode CONTROLLED_FILE_STAMP_TYPE_UNSUPPORTED = new ErrorCode(1_080_000_013, "当前受控文件类型不支持盖章");
    ErrorCode CONTROLLED_FILE_STAMP_GENERATION_FAILED = new ErrorCode(1_080_000_014, "受控文件盖章失败");
    ErrorCode CONTROLLED_FILE_STAMP_RETRY_NOT_ALLOWED = new ErrorCode(1_080_000_015, "当前受控文件不允许发起盖章重试");

}
