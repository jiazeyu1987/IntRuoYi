package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.util.collection.CollectionUtils;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccElectronicSignatureAuthorizationDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccElectronicSignatureAuthorizationMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

@Service
@Validated
public class DccElectronicSignatureAuthorizationServiceImpl implements DccElectronicSignatureAuthorizationService {

    @Resource
    private DccElectronicSignatureAuthorizationMapper authorizationMapper;

    @Override
    public boolean isElectronicSignatureEnabled(Long userId) {
        if (userId == null) {
            return false;
        }
        DccElectronicSignatureAuthorizationDO authorization = authorizationMapper.selectByUserId(userId);
        return authorization == null || Boolean.TRUE.equals(authorization.getElectronicSignatureEnabled());
    }

    @Override
    public Map<Long, Boolean> getAuthorizationMap(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return CollectionUtils.convertMap(
                authorizationMapper.selectListByUserIds(userIds),
                DccElectronicSignatureAuthorizationDO::getUserId,
                item -> Boolean.TRUE.equals(item.getElectronicSignatureEnabled()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAuthorization(Long userId, boolean enabled) {
        DccElectronicSignatureAuthorizationDO existing = authorizationMapper.selectByUserId(userId);
        if (existing == null) {
            authorizationMapper.insert(DccElectronicSignatureAuthorizationDO.builder()
                    .userId(userId)
                    .electronicSignatureEnabled(enabled)
                    .build());
            return;
        }
        authorizationMapper.updateById(DccElectronicSignatureAuthorizationDO.builder()
                .id(existing.getId())
                .electronicSignatureEnabled(enabled)
                .build());
    }
}
