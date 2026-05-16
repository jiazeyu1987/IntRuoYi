package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadPreviewReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PREVIEW_PDF_ONLY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED;

@Service
public class DccControlledFileUploadServiceImpl implements DccControlledFileUploadService {

    private static final String ORIGINAL_DIRECTORY = "dcc/original";

    @Resource
    private FileService fileService;
    @Resource
    private FileMapper fileMapper;
    @Resource
    private DccControlledPreviewWatermarkService watermarkService;

    @Override
    public DccControlledFileUploadRespVO uploadPreviewFile(Long userId, DccControlledFileUploadPreviewReqVO reqVO) throws Exception {
        MultipartFile file = validatePreviewFile(reqVO);
        byte[] content = IoUtil.readBytes(file.getInputStream());
        String url = fileService.createFile(content, file.getOriginalFilename(), ORIGINAL_DIRECTORY, file.getContentType());
        FileDO storedFile = fileMapper.selectFirstOne(FileDO::getUrl, url);
        if (storedFile == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        DccControlledFileUploadRespVO respVO = new DccControlledFileUploadRespVO();
        respVO.setFileId(storedFile.getId());
        respVO.setFileName(storedFile.getName());
        respVO.setContentType(file.getContentType());
        respVO.setFileSize(file.getSize());
        respVO.setWatermark(watermarkService.build(userId, "preview", storedFile.getName()));
        return respVO;
    }

    private MultipartFile validatePreviewFile(DccControlledFileUploadPreviewReqVO reqVO) {
        if (reqVO == null || reqVO.getFiles() == null || reqVO.getFiles().length != 1 || reqVO.getFiles()[0] == null
                || reqVO.getFiles()[0].isEmpty()) {
            throw exception(CONTROLLED_FILE_UPLOAD_PREVIEW_SINGLE_FILE_REQUIRED);
        }
        MultipartFile file = reqVO.getFiles()[0];
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())
                || StrUtil.isBlank(file.getOriginalFilename())
                || !StrUtil.endWithIgnoreCase(file.getOriginalFilename(), ".pdf")) {
            throw exception(CONTROLLED_FILE_UPLOAD_PREVIEW_PDF_ONLY);
        }
        return file;
    }
}
