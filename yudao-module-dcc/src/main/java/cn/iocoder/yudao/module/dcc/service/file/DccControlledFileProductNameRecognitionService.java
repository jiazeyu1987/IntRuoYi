package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileProductNameRecognitionRespVO;

public interface DccControlledFileProductNameRecognitionService {

    DccControlledFileProductNameRecognitionRespVO recognizeProductName(Long userId, Long id);

}
