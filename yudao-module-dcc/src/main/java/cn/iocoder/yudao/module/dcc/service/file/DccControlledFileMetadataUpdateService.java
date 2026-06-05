package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileMetadataUpdateReqVO;

public interface DccControlledFileMetadataUpdateService {

    String DOC_CONTROL_ROLE_CODE = "doc_control";

    String SUPER_ADMIN_ROLE_CODE = "super_admin";

    void updateMetadata(Long userId, Long id, DccControlledFileMetadataUpdateReqVO reqVO);

}
