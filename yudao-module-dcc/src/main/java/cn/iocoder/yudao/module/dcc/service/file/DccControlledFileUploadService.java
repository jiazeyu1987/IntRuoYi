package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileUploadReqVO;

public interface DccControlledFileUploadService {

    DccControlledFileUploadRespVO uploadOriginalFile(FileUploadReqVO reqVO) throws Exception;
}
