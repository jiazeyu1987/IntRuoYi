package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileAccessLogDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileStampDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileAccessLogMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileStampMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessResultEnum;
import cn.iocoder.yudao.module.dcc.enums.DccAccessSubjectTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccAccessTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccStampStatusEnum;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
import cn.iocoder.yudao.module.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ACCESS_DENIED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_STAMP_GENERATION_FAILED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_STAMP_RETRY_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_STAMP_TYPE_UNSUPPORTED;

@Service
public class DccControlledFileFinalizationServiceImpl implements DccControlledFileFinalizationService {

    private static final String STAMP_TEXT = "CONTROLLED COPY";
    private static final String STAMP_DIRECTORY = "dcc/stamped";

    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileStampMapper stampMapper;
    @Resource
    private DccControlledFileAccessLogMapper accessLogMapper;
    @Resource
    private DccDirectoryAccessRuleMapper accessRuleMapper;
    @Resource
    private FileMapper fileMapper;
    @Resource
    private FileService fileService;
    @Resource
    private NotifyMessageSendApi notifyMessageSendApi;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private PermissionApi permissionApi;
    @Resource
    private DccPdfStampService pdfStampService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleProcessInstanceStatusChanged(BpmProcessInstanceStatusEvent event) {
        Long fileId = Long.valueOf(event.getBusinessKey());
        DccControlledFileDO file = controlledFileMapper.selectById(fileId);
        if (file == null) {
            return;
        }
        if (BpmProcessInstanceStatusEnum.APPROVE.getStatus().equals(event.getStatus())) {
            handleApprove(file);
            return;
        }
        if (BpmProcessInstanceStatusEnum.REJECT.getStatus().equals(event.getStatus())) {
            controlledFileMapper.updateById(DccControlledFileDO.builder()
                    .id(file.getId())
                    .status(DccControlledFileStatusEnum.REJECTED.getStatus())
                    .rejectedTime(LocalDateTime.now())
                    .rejectReason(event.getReason())
                    .build());
            Map<String, Object> rejectedParams = new HashMap<>();
            rejectedParams.put("title", file.getTitle());
            rejectedParams.put("version", file.getVersionNo());
            rejectedParams.put("reason", StrUtil.blankToDefault(event.getReason(), "无"));
            sendNotify(file.getRequesterId(), "dcc_controlled_file_rejected", rejectedParams);
            return;
        }
        if (BpmProcessInstanceStatusEnum.CANCEL.getStatus().equals(event.getStatus())
                && DccControlledFileStatusEnum.APPROVING.getStatus().equals(file.getStatus())) {
            controlledFileMapper.updateById(DccControlledFileDO.builder()
                    .id(file.getId())
                    .status(DccControlledFileStatusEnum.WITHDRAWN.getStatus())
                    .rejectReason(event.getReason())
                    .build());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void retryStamp(Long id) {
        DccControlledFileDO file = controlledFileMapper.selectById(id);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!DccControlledFileStatusEnum.STAMP_FAILED.getStatus().equals(file.getStatus())) {
            throw exception(CONTROLLED_FILE_STAMP_RETRY_NOT_ALLOWED);
        }
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(file.getId())
                .status(DccControlledFileStatusEnum.STAMPING.getStatus())
                .build());
        stampAndPublish(file);
    }

    @Override
    public DccControlledFileBinary readPreviewFile(Long userId, Long id) {
        return readBinary(userId, id, DccAccessTypeEnum.PREVIEW);
    }

    @Override
    public DccControlledFileBinary readDownloadFile(Long userId, Long id) {
        return readBinary(userId, id, DccAccessTypeEnum.DOWNLOAD);
    }

    private void handleApprove(DccControlledFileDO file) {
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(file.getId())
                .status(DccControlledFileStatusEnum.STAMPING.getStatus())
                .approvedTime(LocalDateTime.now())
                .build());
        stampAndPublish(file);
    }

    private void stampAndPublish(DccControlledFileDO file) {
        DccControlledFileStampDO stamp = DccControlledFileStampDO.builder()
                .controlledFileId(file.getId())
                .stampType("PDF")
                .templateId("DCC_CONTROLLED_PDF")
                .rendererType("PDFBOX")
                .stampText(STAMP_TEXT)
                .outputFormat("pdf")
                .sourceFileId(file.getOriginalFileId())
                .status(String.valueOf(DccStampStatusEnum.PENDING.getStatus()))
                .build();
        stampMapper.insert(stamp);

        try {
            FileDO originalFile = fileMapper.selectById(file.getOriginalFileId());
            if (originalFile == null || !isPdf(originalFile)) {
                throw exception(CONTROLLED_FILE_STAMP_TYPE_UNSUPPORTED);
            }
            byte[] originalContent = fileService.getFileContent(originalFile.getConfigId(), originalFile.getPath());
            byte[] stampedContent = pdfStampService.stamp(originalContent, STAMP_TEXT);
            String stampedName = FileUtil.mainName(originalFile.getName()) + "_controlled.pdf";
            String stampedUrl = fileService.createFile(stampedContent, stampedName, STAMP_DIRECTORY, "application/pdf");
            FileDO stampedFile = fileMapper.selectFirstOne(FileDO::getUrl, stampedUrl);
            if (stampedFile == null) {
                throw exception(CONTROLLED_FILE_STAMP_GENERATION_FAILED);
            }

            stampMapper.updateById(DccControlledFileStampDO.builder()
                    .id(stamp.getId())
                    .outputFileId(stampedFile.getId())
                    .status(String.valueOf(DccStampStatusEnum.SUCCESS.getStatus()))
                    .build());
            controlledFileMapper.updateById(DccControlledFileDO.builder()
                    .id(file.getId())
                    .stampedFileId(stampedFile.getId())
                    .status(DccControlledFileStatusEnum.STAMPED.getStatus())
                    .stampedTime(LocalDateTime.now())
                    .build());
            Map<String, Object> approvedParams = new HashMap<>();
            approvedParams.put("title", file.getTitle());
            approvedParams.put("version", file.getVersionNo());
            sendNotify(file.getRequesterId(), "dcc_controlled_file_approved", approvedParams);
        } catch (Exception ex) {
            stampMapper.updateById(DccControlledFileStampDO.builder()
                    .id(stamp.getId())
                    .status(String.valueOf(DccStampStatusEnum.FAILED.getStatus()))
                    .errorMessage(ex.getMessage())
                    .build());
            controlledFileMapper.updateById(DccControlledFileDO.builder()
                    .id(file.getId())
                    .status(DccControlledFileStatusEnum.STAMP_FAILED.getStatus())
                    .build());
            Map<String, Object> failedParams = new HashMap<>();
            failedParams.put("title", file.getTitle());
            failedParams.put("version", file.getVersionNo());
            failedParams.put("reason", StrUtil.blankToDefault(ex.getMessage(), "未知错误"));
            sendNotify(file.getRequesterId(), "dcc_controlled_file_stamp_failed", failedParams);
        }
    }

    private DccControlledFileBinary readBinary(Long userId, Long id, DccAccessTypeEnum accessType) {
        DccControlledFileDO file = controlledFileMapper.selectById(id);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!canAccess(userId, file, accessType)) {
            recordAccess(file.getId(), userId, accessType, false, "ACCESS_DENIED");
            throw exception(CONTROLLED_FILE_ACCESS_DENIED);
        }
        FileDO stampedFile = fileMapper.selectById(file.getStampedFileId());
        try {
            byte[] content = fileService.getFileContent(stampedFile.getConfigId(), stampedFile.getPath());
            recordAccess(file.getId(), userId, accessType, true, "OK");
            return new DccControlledFileBinary(stampedFile.getName(), stampedFile.getType(), content);
        } catch (Exception ex) {
            recordAccess(file.getId(), userId, accessType, false, ex.getMessage());
            throw exception(CONTROLLED_FILE_ACCESS_DENIED);
        }
    }

    private boolean canAccess(Long userId, DccControlledFileDO file, DccAccessTypeEnum accessType) {
        if (!DccControlledFileStatusEnum.STAMPED.getStatus().equals(file.getStatus()) || file.getStampedFileId() == null) {
            return false;
        }
        AdminUserRespDTO user = adminUserApi.getUser(userId);
        if (user == null) {
            return false;
        }
        List<DccDirectoryAccessRuleDO> rules = accessRuleMapper.selectListByDirectoryId(file.getDirectoryId());
        return rules.stream()
                .filter(rule -> Boolean.TRUE.equals(rule.getActive()))
                .filter(rule -> matchesSubject(rule, userId, user))
                .anyMatch(rule -> accessType == DccAccessTypeEnum.PREVIEW
                        ? Boolean.TRUE.equals(rule.getCanPreview())
                        : Boolean.TRUE.equals(rule.getCanDownload()));
    }

    private boolean matchesSubject(DccDirectoryAccessRuleDO rule, Long userId, AdminUserRespDTO user) {
        String subjectType = rule.getSubjectType();
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.USER) && userId.equals(rule.getSubjectId())) {
            return true;
        }
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.DEPT) && user.getDeptId() != null && user.getDeptId().equals(rule.getSubjectId())) {
            return true;
        }
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.POSITION) && user.getPostIds() != null && user.getPostIds().contains(rule.getSubjectId())) {
            return true;
        }
        return matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.ROLE)
                && permissionApi.getUserRoleIdListByRoleIds(List.of(rule.getSubjectId())).contains(userId);
    }

    private boolean matchesSubjectType(String actual, DccAccessSubjectTypeEnum expected) {
        return String.valueOf(expected.getType()).equals(actual) || expected.name().equalsIgnoreCase(actual);
    }

    private void recordAccess(Long fileId, Long userId, DccAccessTypeEnum accessType, boolean allowed, String reason) {
        accessLogMapper.insert(DccControlledFileAccessLogDO.builder()
                .controlledFileId(fileId)
                .userId(userId)
                .actionType(accessType.name())
                .result(allowed ? DccAccessResultEnum.ALLOWED.name() : DccAccessResultEnum.DENIED.name())
                .reason(reason)
                .build());
    }

    private void sendNotify(Long userId, String templateCode, Map<String, Object> templateParams) {
        NotifySendSingleToUserReqDTO reqDTO = new NotifySendSingleToUserReqDTO();
        reqDTO.setUserId(userId);
        reqDTO.setTemplateCode(templateCode);
        reqDTO.setTemplateParams(templateParams);
        notifyMessageSendApi.sendSingleMessageToAdmin(reqDTO);
    }

    private boolean isPdf(FileDO file) {
        return (file.getType() != null && file.getType().toLowerCase().contains("pdf"))
                || (file.getName() != null && file.getName().toLowerCase().endsWith(".pdf"));
    }
}
