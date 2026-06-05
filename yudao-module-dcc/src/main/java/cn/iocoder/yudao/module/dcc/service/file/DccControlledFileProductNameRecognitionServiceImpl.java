package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileProductNameRecognitionRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_EMPTY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_SOURCE_MISSING;

@Service
public class DccControlledFileProductNameRecognitionServiceImpl
        implements DccControlledFileProductNameRecognitionService {

    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private FileService fileService;
    @Resource
    private PermissionApi permissionApi;
    @Resource
    private DccProductNameCodexCliClient codexCliClient;

    @Override
    public DccControlledFileProductNameRecognitionRespVO recognizeProductName(Long userId, Long id) {
        validateDocControlRole(userId);

        DccControlledFileDO controlledFile = controlledFileMapper.selectById(id);
        if (controlledFile == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        FileDO sourceFile = requireSourceFile(controlledFile);
        byte[] sourceContent = readSourceContent(sourceFile);

        String recognizedProductName = StrUtil.trimToNull(codexCliClient.recognizeProductName(
                new DccProductNameRecognitionCommand(
                        controlledFile.getId(),
                        sourceFile.getId(),
                        sourceFile.getName(),
                        sourceFile.getType(),
                        sourceContent)));
        if (recognizedProductName == null) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_EMPTY);
        }

        int updatedRows = controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(controlledFile.getId())
                .productName(recognizedProductName)
                .build());
        if (updatedRows != 1) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "database update affected " + updatedRows + " rows");
        }

        DccControlledFileProductNameRecognitionRespVO respVO =
                new DccControlledFileProductNameRecognitionRespVO();
        respVO.setControlledFileId(controlledFile.getId());
        respVO.setProductName(recognizedProductName);
        return respVO;
    }

    private void validateDocControlRole(Long userId) {
        if (!permissionApi.hasAnyRoles(userId, DccControlledFileMetadataUpdateService.DOC_CONTROL_ROLE_CODE,
                DccControlledFileMetadataUpdateService.SUPER_ADMIN_ROLE_CODE)) {
            throw exception(CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED);
        }
    }

    private FileDO requireSourceFile(DccControlledFileDO controlledFile) {
        if (controlledFile.getSourceFileId() == null) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_SOURCE_MISSING);
        }
        FileDO sourceFile = fileService.getFile(controlledFile.getSourceFileId());
        if (sourceFile == null || sourceFile.getConfigId() == null || StrUtil.isBlank(sourceFile.getPath())) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_SOURCE_MISSING);
        }
        return sourceFile;
    }

    private byte[] readSourceContent(FileDO sourceFile) {
        try {
            byte[] content = fileService.getFileContent(sourceFile.getConfigId(), sourceFile.getPath());
            if (ArrayUtil.isEmpty(content)) {
                throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_SOURCE_MISSING);
            }
            return content;
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "source file content read failed: " + StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }
}
