package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOwnerMatrixSaveReqVO;
import org.springframework.stereotype.Service;

import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_INVALID;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED;

@Service
public class RuntimeOpsResponsibilityServiceImpl implements RuntimeOpsResponsibilityService {

    private final RuntimeOpsOwnerMatrixStore ownerMatrixStore;

    public RuntimeOpsResponsibilityServiceImpl(RuntimeOpsOwnerMatrixStore ownerMatrixStore) {
        this.ownerMatrixStore = ownerMatrixStore;
    }

    @Override
    public List<RuntimeControlOwnerMatrixRespVO> getOwnerMatrix(String environment, String action) {
        return ownerMatrixStore.list().stream()
                .filter(owner -> StrUtil.isBlank(environment) || environment.equals(owner.getEnvironment()))
                .filter(owner -> StrUtil.isBlank(action) || action.equals(owner.getAction()))
                .toList();
    }

    @Override
    public RuntimeControlOwnerMatrixRespVO createOwner(RuntimeControlOwnerMatrixSaveReqVO reqVO) {
        validateSaveReq(reqVO);
        return ownerMatrixStore.save(copyToResp(null, reqVO));
    }

    @Override
    public RuntimeControlOwnerMatrixRespVO updateOwner(Long id, RuntimeControlOwnerMatrixSaveReqVO reqVO) {
        validateSaveReq(reqVO);
        if (id == null || ownerMatrixStore.findById(id) == null) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "责任人矩阵不存在：" + id);
        }
        return ownerMatrixStore.save(copyToResp(id, reqVO));
    }

    @Override
    public List<RuntimeControlOwnerMatrixRespVO> getRequiredOwners(String environment, String action) {
        return getOwnerMatrix(environment, action).stream()
                .filter(owner -> Boolean.TRUE.equals(owner.getRequired()))
                .toList();
    }

    @Override
    public String findMissingRequiredOwnerReason(String environment, String action) {
        List<RuntimeControlOwnerMatrixRespVO> requiredOwners = getRequiredOwners(environment, action);
        if (requiredOwners.isEmpty()) {
            return "缺少必填责任人矩阵：" + environment + "/" + action;
        }
        List<String> missingRoles = requiredOwners.stream()
                .filter(owner -> owner.getOwnerUserId() == null)
                .map(RuntimeControlOwnerMatrixRespVO::getRole)
                .toList();
        if (!missingRoles.isEmpty()) {
            return "必填责任人缺失：" + environment + "/" + action + "/" + String.join(",", missingRoles);
        }
        return null;
    }

    @Override
    public void validateRequiredOwners(String environment, String action) {
        String missingReason = findMissingRequiredOwnerReason(environment, action);
        if (missingReason != null) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "责任人: " + missingReason);
        }
    }

    private void validateSaveReq(RuntimeControlOwnerMatrixSaveReqVO reqVO) {
        if (StrUtil.isBlank(reqVO.getEnvironment())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "environment");
        }
        if (StrUtil.isBlank(reqVO.getAction())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "action");
        }
        if (StrUtil.isBlank(reqVO.getRole())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "role");
        }
        if (reqVO.getRequired() == null) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "required");
        }
    }

    private RuntimeControlOwnerMatrixRespVO copyToResp(Long id, RuntimeControlOwnerMatrixSaveReqVO reqVO) {
        RuntimeControlOwnerMatrixRespVO respVO = new RuntimeControlOwnerMatrixRespVO();
        respVO.setId(id);
        respVO.setEnvironment(StrUtil.trim(reqVO.getEnvironment()));
        respVO.setAction(StrUtil.trim(reqVO.getAction()));
        respVO.setRole(StrUtil.trim(reqVO.getRole()));
        respVO.setRequired(reqVO.getRequired());
        respVO.setOwnerUserId(reqVO.getOwnerUserId());
        respVO.setOwnerName(StrUtil.trim(reqVO.getOwnerName()));
        respVO.setEscalationPath(StrUtil.trim(reqVO.getEscalationPath()));
        return respVO;
    }
}
