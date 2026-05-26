package cn.iocoder.yudao.module.dcc.service.permission;

import cn.iocoder.yudao.module.dcc.dal.dataobject.permission.DccNasAclIdentityMappingDO;

import java.util.List;

public interface DccNasPrincipalMappingService {

    DccNasAclIdentityMappingDO saveMapping(SaveMappingCommand command);

    List<UnmappedPrincipal> listUnmappedPrincipals(Long taskId);

    record SaveMappingCommand(String sid,
                              String domainName,
                              String accountName,
                              String accountDisplayName,
                              String accountType,
                              String targetSubjectType,
                              Long targetSubjectId,
                              Long mappedByUserId) {
    }

    record UnmappedPrincipal(String sid,
                             String sidHash,
                             int aceCount,
                             String firstNasPath) {
    }
}
