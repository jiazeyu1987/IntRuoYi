package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormControlledActionCloseReason;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormControlledActionLifecycleAdapter;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_OBSOLETE_NOT_ALLOWED;

@Service
public class DccControlledFileObsoleteFormLifecycleAdapter implements FormControlledActionLifecycleAdapter {

    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileCategoryPermissionSupport permissionSupport;
    @Resource
    private DccControlledFileFormActionPendingService pendingService;

    @Override
    public boolean supports(BusinessActionContext context) {
        return context != null
                && DccControlledFileFormActionPendingService.SYSTEM_CODE.equals(context.getSystemCode())
                && DccControlledFileFormActionPendingService.OBJECT_TYPE_CONTROLLED_FILE.equals(context.getObjectType())
                && DccControlledFileFormActionPendingService.ACTION_OBSOLETE.equals(context.getActionCode());
    }

    @Override
    public void preflight(BusinessActionContext context, Long applicantUserId, Map<String, Object> formData) {
        Long controlledFileId = parseControlledFileId(context);
        DccControlledFileDO file = controlledFileMapper.selectById(controlledFileId);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!DccControlledFileStatusEnum.ACTIVE.getStatus().equals(file.getStatus())
                || !permissionSupport.hasCategoryPermission(file.getCategoryId(), applicantUserId,
                DccFileCategoryPermissionActionEnum.OBSOLETE)) {
            throw exception(CONTROLLED_FILE_OBSOLETE_NOT_ALLOWED);
        }
        pendingService.requireNoOpenObsoleteAction(controlledFileId);
    }

    @Override
    public void openPending(FormActionInstance instance) {
        // Pending is derived from bpm_form_action_instance status; no duplicate domain pending table is created.
    }

    @Override
    public void closePending(FormActionInstance instance, FormControlledActionCloseReason reason) {
        // Closing is derived from bpm_form_action_instance terminal status; keep DCC as the state owner.
    }

    private Long parseControlledFileId(BusinessActionContext context) {
        try {
            return Long.valueOf(context.getObjectId());
        } catch (NumberFormatException ex) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
    }

}
