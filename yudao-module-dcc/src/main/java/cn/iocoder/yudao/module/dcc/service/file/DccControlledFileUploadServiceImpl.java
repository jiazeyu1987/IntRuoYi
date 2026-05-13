package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.io.IoUtil;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileUploadReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;

@Service
public class DccControlledFileUploadServiceImpl implements DccControlledFileUploadService {

    private static final String ORIGINAL_DIRECTORY = "dcc/original";

    @Resource
    private FileService fileService;
    @Resource
    private FileMapper fileMapper;

    @Override
    public DccControlledFileUploadRespVO uploadOriginalFile(FileUploadReqVO reqVO) throws Exception {
        byte[] content = IoUtil.readBytes(reqVO.getFile().getInputStream());
        String url = fileService.createFile(content, reqVO.getFile().getOriginalFilename(),
                ORIGINAL_DIRECTORY, reqVO.getFile().getContentType());
        FileDO file = fileMapper.selectFirstOne(FileDO::getUrl, url);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        DccControlledFileUploadRespVO respVO = new DccControlledFileUploadRespVO();
        respVO.setFileId(file.getId());
        respVO.setFileName(file.getName());
        return respVO;
    }
}
