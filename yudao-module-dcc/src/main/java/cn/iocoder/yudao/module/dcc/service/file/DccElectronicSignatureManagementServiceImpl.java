package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.collection.CollectionUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignatureAuthorizationPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignatureAuthorizationRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignaturePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignatureRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileSignatureMapper;
import cn.iocoder.yudao.module.system.controller.admin.user.vo.user.UserPageReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.system.enums.ErrorCodeConstants.USER_NOT_EXISTS;

@Service
@Validated
public class DccElectronicSignatureManagementServiceImpl implements DccElectronicSignatureManagementService {

    @Resource
    private DccControlledFileSignatureMapper signatureMapper;
    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private AdminUserService adminUserService;
    @Resource
    private DccElectronicSignatureAuthorizationService authorizationService;

    @Override
    public PageResult<DccElectronicSignatureRespVO> getSignaturePage(DccElectronicSignaturePageReqVO reqVO) {
        PageResult<DccControlledFileSignatureDO> pageResult = signatureMapper.selectPage(reqVO);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return PageResult.empty(pageResult.getTotal());
        }
        Set<Long> controlledFileIds = CollectionUtils.convertSet(pageResult.getList(),
                DccControlledFileSignatureDO::getControlledFileId);
        Set<Long> actorIds = CollectionUtils.convertSet(pageResult.getList(), DccControlledFileSignatureDO::getActorId);
        Map<Long, DccControlledFileDO> controlledFileMap = CollectionUtils.convertMap(
                controlledFileMapper.selectBatchIds(controlledFileIds), DccControlledFileDO::getId);
        Map<Long, AdminUserDO> actorMap = CollectionUtils.convertMap(
                adminUserService.getUserList(actorIds), AdminUserDO::getId);
        return new PageResult<>(CollectionUtils.convertList(pageResult.getList(), signature ->
                toSignatureRespVO(signature, controlledFileMap.get(signature.getControlledFileId()),
                        actorMap.get(signature.getActorId()))), pageResult.getTotal());
    }

    @Override
    public PageResult<DccElectronicSignatureAuthorizationRespVO> getAuthorizationPage(
            DccElectronicSignatureAuthorizationPageReqVO reqVO) {
        UserPageReqVO userPageReqVO = new UserPageReqVO();
        userPageReqVO.setPageNo(reqVO.getPageNo());
        userPageReqVO.setPageSize(reqVO.getPageSize());
        userPageReqVO.setUsername(reqVO.getUsername());
        userPageReqVO.setMobile(reqVO.getMobile());
        userPageReqVO.setStatus(reqVO.getStatus());
        PageResult<AdminUserDO> userPage = adminUserService.getUserPage(userPageReqVO);
        if (CollUtil.isEmpty(userPage.getList())) {
            return PageResult.empty(userPage.getTotal());
        }
        Map<Long, Boolean> authorizationMap = authorizationService.getAuthorizationMap(
                CollectionUtils.convertSet(userPage.getList(), AdminUserDO::getId));
        return new PageResult<>(CollectionUtils.convertList(userPage.getList(), user ->
                toAuthorizationRespVO(user, authorizationMap.get(user.getId()))), userPage.getTotal());
    }

    @Override
    public void updateAuthorization(Long userId, boolean enabled) {
        if (adminUserService.getUser(userId) == null) {
            throw exception(USER_NOT_EXISTS);
        }
        authorizationService.updateAuthorization(userId, enabled);
    }

    private DccElectronicSignatureRespVO toSignatureRespVO(DccControlledFileSignatureDO signature,
                                                           DccControlledFileDO controlledFile,
                                                           AdminUserDO actor) {
        DccElectronicSignatureRespVO respVO = new DccElectronicSignatureRespVO();
        respVO.setId(signature.getId());
        respVO.setControlledFileId(signature.getControlledFileId());
        respVO.setControlledFileTitle(controlledFile != null ? controlledFile.getTitle() : null);
        respVO.setControlledFileNumber(controlledFile != null ? controlledFile.getFileNumber() : null);
        respVO.setControlledFileStatus(controlledFile != null ? controlledFile.getStatus() : null);
        respVO.setTaskId(signature.getTaskId());
        respVO.setActorId(signature.getActorId());
        respVO.setActorUsername(actor != null ? actor.getUsername() : null);
        respVO.setActorNickname(actor != null ? actor.getNickname() : null);
        respVO.setActionType(signature.getActionType());
        respVO.setSignatureMode(signature.getSignatureMode());
        respVO.setPasswordVerified(signature.getPasswordVerified());
        respVO.setComment(signature.getComment());
        respVO.setSignedAt(signature.getSignedAt());
        return respVO;
    }

    private DccElectronicSignatureAuthorizationRespVO toAuthorizationRespVO(AdminUserDO user,
                                                                            Boolean enabled) {
        DccElectronicSignatureAuthorizationRespVO respVO = new DccElectronicSignatureAuthorizationRespVO();
        respVO.setUserId(user.getId());
        respVO.setUsername(user.getUsername());
        respVO.setNickname(user.getNickname());
        respVO.setMobile(user.getMobile());
        respVO.setStatus(user.getStatus());
        respVO.setLoginDate(user.getLoginDate());
        respVO.setElectronicSignatureEnabled(enabled == null || Boolean.TRUE.equals(enabled));
        return respVO;
    }
}
