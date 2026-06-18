package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileProjectCodeRecognitionRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeMapper;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_AMBIGUOUS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_EMPTY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_FAILED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_INVALID_CANDIDATE;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_NO_CANDIDATE;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_SOURCE_MISSING;

@Service
public class DccControlledFileProjectCodeRecognitionServiceImpl
        implements DccControlledFileProjectCodeRecognitionService {

    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccProjectCodeMapper projectCodeMapper;
    @Resource
    private FileService fileService;
    @Resource
    private PermissionApi permissionApi;
    @Resource
    private DccProjectCodeRecognitionCodexCliClient codexCliClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DccControlledFileProjectCodeRecognitionRespVO recognizeProjectCode(Long userId, Long id) {
        validateDocControlRole(userId);

        DccControlledFileDO controlledFile = controlledFileMapper.selectById(id);
        if (controlledFile == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        FileDO sourceFile = requireSourceFile(controlledFile);
        byte[] sourceContent = readSourceContent(sourceFile);
        List<DccProjectCodeDO> candidates = projectCodeMapper.selectEnabledList();
        if (CollUtil.isEmpty(candidates)) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_NO_CANDIDATE);
        }

        DccProjectCodeRecognitionResult recognitionResult = codexCliClient.recognizeProjectCode(
                new DccProjectCodeRecognitionCommand(
                        controlledFile.getId(),
                        sourceFile.getId(),
                        sourceFile.getName(),
                        sourceFile.getType(),
                        sourceContent,
                        candidates.stream().map(this::toCandidate).toList()));
        if (recognitionResult == null || recognitionResult.projectCodeId() == null
                || recognitionResult.matchType() == null) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_EMPTY);
        }

        DccProjectCodeDO matchedProjectCode = validateRecognitionResult(recognitionResult, candidates);
        String matchType = recognitionResult.matchType().name();
        String matchText = StrUtil.trim(recognitionResult.matchText());

        int updatedRows = controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(controlledFile.getId())
                .dccProjectCodeId(matchedProjectCode.getId())
                .productName(matchedProjectCode.getProjectName())
                .productCode(StrUtil.nullToEmpty(matchedProjectCode.getProjectCode()))
                .projectCodeRecognitionType(matchType)
                .projectCodeRecognitionText(matchText)
                .projectCodeRecognizedBy(userId)
                .projectCodeRecognizedTime(LocalDateTime.now())
                .build());
        if (updatedRows != 1) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_FAILED,
                    "database update affected " + updatedRows + " rows");
        }

        DccControlledFileProjectCodeRecognitionRespVO respVO =
                new DccControlledFileProjectCodeRecognitionRespVO();
        respVO.setControlledFileId(controlledFile.getId());
        respVO.setDccProjectCodeId(matchedProjectCode.getId());
        respVO.setProjectName(matchedProjectCode.getProjectName());
        respVO.setProjectCode(StrUtil.nullToEmpty(matchedProjectCode.getProjectCode()));
        respVO.setMatchType(matchType);
        respVO.setMatchText(matchText);
        return respVO;
    }

    private DccProjectCodeRecognitionCommand.Candidate toCandidate(DccProjectCodeDO projectCode) {
        return new DccProjectCodeRecognitionCommand.Candidate(
                projectCode.getId(),
                projectCode.getProjectName(),
                StrUtil.nullToEmpty(projectCode.getProjectCode()),
                projectCode.getCategory(),
                projectCode.getPriority());
    }

    private DccProjectCodeDO validateRecognitionResult(DccProjectCodeRecognitionResult result,
                                                       List<DccProjectCodeDO> candidates) {
        Map<Long, DccProjectCodeDO> candidateById = candidates.stream()
                .collect(Collectors.toMap(DccProjectCodeDO::getId, Function.identity(), (left, right) -> left));
        DccProjectCodeDO matched = candidateById.get(result.projectCodeId());
        if (matched == null) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_INVALID_CANDIDATE);
        }
        return switch (result.matchType()) {
            case PROJECT_NAME -> validateProjectNameMatch(result, matched, candidates);
            case PROJECT_CODE -> validateProjectCodeMatch(result, matched, candidates);
        };
    }

    private DccProjectCodeDO validateProjectNameMatch(DccProjectCodeRecognitionResult result,
                                                      DccProjectCodeDO matched,
                                                      List<DccProjectCodeDO> candidates) {
        String projectName = StrUtil.trimToNull(matched.getProjectName());
        String matchText = StrUtil.trimToNull(result.matchText());
        if (projectName == null || !Objects.equals(projectName, matchText)) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_INVALID_CANDIDATE);
        }
        long sameNameCount = candidates.stream()
                .filter(item -> Objects.equals(item.getProjectName(), projectName))
                .count();
        if (sameNameCount != 1) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_AMBIGUOUS,
                    "projectName=" + projectName);
        }
        return matched;
    }

    private DccProjectCodeDO validateProjectCodeMatch(DccProjectCodeRecognitionResult result,
                                                      DccProjectCodeDO matched,
                                                      List<DccProjectCodeDO> candidates) {
        String projectCode = StrUtil.trimToNull(matched.getProjectCode());
        String matchText = StrUtil.trimToNull(result.matchText());
        if (projectCode == null || !Objects.equals(projectCode, matchText)) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_INVALID_CANDIDATE);
        }
        long sameCodeCount = candidates.stream()
                .filter(item -> Objects.equals(StrUtil.trimToNull(item.getProjectCode()), projectCode))
                .count();
        if (sameCodeCount != 1) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_AMBIGUOUS,
                    "projectCode=" + projectCode);
        }
        return matched;
    }

    private void validateDocControlRole(Long userId) {
        if (!permissionApi.hasAnyRoles(userId, DccControlledFileMetadataUpdateService.DOC_CONTROL_ROLE_CODE)) {
            throw exception(CONTROLLED_FILE_METADATA_UPDATE_NOT_ALLOWED);
        }
    }

    private FileDO requireSourceFile(DccControlledFileDO controlledFile) {
        if (controlledFile.getSourceFileId() == null) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_SOURCE_MISSING);
        }
        FileDO sourceFile = fileService.getFile(controlledFile.getSourceFileId());
        if (sourceFile == null || sourceFile.getConfigId() == null || StrUtil.isBlank(sourceFile.getPath())) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_SOURCE_MISSING);
        }
        return sourceFile;
    }

    private byte[] readSourceContent(FileDO sourceFile) {
        try {
            byte[] content = fileService.getFileContent(sourceFile.getConfigId(), sourceFile.getPath());
            if (ArrayUtil.isEmpty(content)) {
                throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_SOURCE_MISSING);
            }
            return content;
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(CONTROLLED_FILE_PROJECT_CODE_RECOGNITION_FAILED,
                    "source file content read failed: "
                            + StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }
}
