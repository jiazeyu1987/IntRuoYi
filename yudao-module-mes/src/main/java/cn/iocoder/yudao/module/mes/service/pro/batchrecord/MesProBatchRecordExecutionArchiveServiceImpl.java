package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionArchiveDownloadRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionArchiveGenerateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionArchivePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionArchiveRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordApprovalSnapshotDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionArchiveDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionArchiveEventDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordApprovalSnapshotMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionArchiveEventMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionArchiveMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionSignatureMapper;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_CHECKSUM_MISMATCH;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_EXECUTION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_EXECUTION_NOT_CLOSED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_FILE_PERSIST_FAILED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_FILE_STORAGE_UNAVAILABLE;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_RENDER_FAILED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_RENDERER_UNAVAILABLE;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_SEAL_SIGNATURE_FAILED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_MISSING;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_SOURCE_CHANGED_REGENERATE_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionArchiveErrorCodeConstants.PRO_BATCH_RECORD_ARCHIVE_TYPE_UNSUPPORTED;

@Service
public class MesProBatchRecordExecutionArchiveServiceImpl implements MesProBatchRecordExecutionArchiveService {

    private static final String ARTIFACT_TYPE_PDF = "PDF";
    private static final String ARTIFACT_TYPE_EXCEL = "EXCEL";
    private static final String ARCHIVE_STATUS_GENERATING = "GENERATING";
    private static final String ARCHIVE_STATUS_SEALED = "SEALED";
    private static final String ARCHIVE_STATUS_FAILED = "FAILED";
    private static final String EVENT_GENERATE_START = "GENERATE_START";
    private static final String EVENT_GENERATE_SUCCESS = "GENERATE_SUCCESS";
    private static final String EVENT_GENERATE_FAILED = "GENERATE_FAILED";
    private static final String EVENT_ARCHIVE_SEAL = "ARCHIVE_SEAL";
    private static final String EVENT_DOWNLOAD_SUCCESS = "DOWNLOAD_SUCCESS";
    private static final String EVENT_DOWNLOAD_FAILED = "DOWNLOAD_FAILED";
    private static final String ARCHIVE_DIRECTORY = "mes/edhr/archive";
    private static final String DOMAIN_TRACE_STATUS_VERIFIED = "VERIFIED";
    private static final DateTimeFormatter ARCHIVE_CODE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    @Resource
    private List<MesProBatchRecordExecutionArchiveRenderer> renderers;
    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordExecutionSignatureMapper signatureMapper;
    @Resource
    private MesProBatchRecordApprovalSnapshotMapper approvalSnapshotMapper;
    @Resource
    private MesProBatchRecordExecutionArchiveMapper archiveMapper;
    @Resource
    private MesProBatchRecordExecutionArchiveEventMapper archiveEventMapper;
    @Resource
    private FileService fileService;
    @Resource
    private MesProBatchRecordExecutionSignatureService signatureService;
    @Resource
    private MesProBatchRecordDomainTraceService domainTraceService;

    @Override
    public MesProBatchRecordExecutionArchiveRespVO generateExecutionArchive(
            MesProBatchRecordExecutionArchiveGenerateReqVO reqVO) {
        String artifactType = normalizeArtifactType(reqVO.getArtifactType());
        MesProBatchRecordExecutionDO execution = validateClosedExecution(reqVO.getExecutionId());
        SourceData sourceData = buildSourceData(execution);

        MesProBatchRecordExecutionArchiveDO sameSourceArchive = archiveMapper.selectSealedBySourceHashes(
                execution.getId(), artifactType, sourceData.executionSnapshotHash,
                sourceData.cellValuesHash, sourceData.signatureHash, sourceData.approvalSnapshotHash);
        if (sameSourceArchive != null && !Boolean.TRUE.equals(reqVO.getRegenerate())) {
            return toRespVO(sameSourceArchive, Boolean.FALSE);
        }

        MesProBatchRecordExecutionArchiveDO latestArchive = archiveMapper.selectLatestByExecutionAndType(
                execution.getId(), artifactType);
        if (latestArchive != null && !Boolean.TRUE.equals(reqVO.getRegenerate())) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SOURCE_CHANGED_REGENERATE_REQUIRED);
        }

        Long actorId = SecurityFrameworkUtils.getLoginUserId();
        LocalDateTime now = LocalDateTime.now();
        Integer nextVersion = latestArchive == null ? 1 : latestArchive.getArchiveVersion() + 1;
        MesProBatchRecordExecutionArchiveDO archive = createGeneratingArchive(execution, artifactType, sourceData,
                actorId, now, nextVersion, reqVO.getComment());
        recordEvent(archive.getId(), execution.getId(), EVENT_GENERATE_START, actorId,
                "start archive generation: artifactType=" + artifactType + ", version=" + nextVersion, null);

        MesProBatchRecordExecutionArchiveRenderer renderer = requireRendererWithFailureEvent(archive, actorId, artifactType);
        MesProBatchRecordExecutionArchiveRenderResult renderResult = renderArchive(archive, renderer, sourceData, actorId, now);
        Long fileId = persistArchiveFile(archive, actorId, renderResult);
        Long sealSignatureId;
        try {
            sealSignatureId = recordSealSignature(archive, actorId, reqVO.getSealPassword(), reqVO.getComment());
        } catch (RuntimeException ex) {
            deleteCreatedArchiveFile(fileId, ex);
            throw ex;
        }

        archive.setArchiveStatus(ARCHIVE_STATUS_SEALED)
                .setFileId(fileId)
                .setFileName(renderResult.getFileName())
                .setContentType(renderResult.getContentType())
                .setFileSize(renderResult.getFileSize())
                .setSha256(renderResult.getSha256())
                .setRenderSourceVersion(renderResult.getRenderSourceVersion())
                .setSealSignatureId(sealSignatureId)
                .setSealedBy(actorId)
                .setSealedAt(LocalDateTime.now())
                .setFailureReason(null);
        archiveMapper.updateById(archive);
        recordEvent(archive.getId(), execution.getId(), EVENT_GENERATE_SUCCESS, actorId,
                "archive generated: fileId=" + fileId + ", sha256=" + renderResult.getSha256(), null);
        recordEvent(archive.getId(), execution.getId(), EVENT_ARCHIVE_SEAL, actorId,
                "archive sealed: sealSignatureId=" + sealSignatureId, null);
        return toRespVO(archive, Boolean.TRUE);
    }

    @Override
    public PageResult<MesProBatchRecordExecutionArchiveRespVO> getExecutionArchivePage(
            MesProBatchRecordExecutionArchivePageReqVO pageReqVO) {
        LambdaQueryWrapperX<MesProBatchRecordExecutionArchiveDO> wrapper =
                new LambdaQueryWrapperX<MesProBatchRecordExecutionArchiveDO>()
                        .eqIfPresent(MesProBatchRecordExecutionArchiveDO::getExecutionId, pageReqVO.getExecutionId())
                        .eqIfPresent(MesProBatchRecordExecutionArchiveDO::getArtifactType,
                                normalizeOptionalArtifactType(pageReqVO.getArtifactType()))
                        .eqIfPresent(MesProBatchRecordExecutionArchiveDO::getArchiveStatus, pageReqVO.getArchiveStatus())
                        .betweenIfPresent(MesProBatchRecordExecutionArchiveDO::getGeneratedAt,
                                pageReqVO.getGeneratedTimeStart(), pageReqVO.getGeneratedTimeEnd())
                        .orderByDesc(MesProBatchRecordExecutionArchiveDO::getArchiveVersion)
                        .orderByDesc(MesProBatchRecordExecutionArchiveDO::getId);
        List<Long> executionIds = selectExecutionIdsForPageFilter(pageReqVO);
        if (executionIds != null && executionIds.isEmpty()) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        if (executionIds != null) {
            wrapper.in(MesProBatchRecordExecutionArchiveDO::getExecutionId, executionIds);
        }
        PageResult<MesProBatchRecordExecutionArchiveDO> pageResult = archiveMapper.selectPage(pageReqVO, wrapper);
        return new PageResult<>(pageResult.getList().stream().map(archive -> toRespVO(archive, null)).toList(),
                pageResult.getTotal());
    }

    @Override
    public MesProBatchRecordExecutionArchiveRespVO getLatestExecutionArchive(Long executionId, String artifactType) {
        MesProBatchRecordExecutionArchiveDO archive = archiveMapper.selectLatestByExecutionAndType(
                executionId, normalizeArtifactType(artifactType));
        if (archive == null) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_NOT_EXISTS);
        }
        return toRespVO(archive, Boolean.FALSE);
    }

    @Override
    public MesProBatchRecordExecutionArchiveDownloadRespVO downloadExecutionArchive(Long id) {
        MesProBatchRecordExecutionArchiveDO archive = archiveMapper.selectById(id);
        if (archive == null || !ARCHIVE_STATUS_SEALED.equals(archive.getArchiveStatus())) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_NOT_EXISTS);
        }
        Long actorId = SecurityFrameworkUtils.getLoginUserId();
        byte[] content;
        try {
            FileDO file = fileService.getFile(archive.getFileId());
            if (file == null || file.getConfigId() == null || StrUtil.isBlank(file.getPath())) {
                recordDownloadFailure(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_FILE_STORAGE_UNAVAILABLE);
                throw exception(PRO_BATCH_RECORD_ARCHIVE_FILE_STORAGE_UNAVAILABLE);
            }
            content = fileService.getFileContent(file.getConfigId(), file.getPath());
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            recordDownloadFailure(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_FILE_STORAGE_UNAVAILABLE);
            throw exception(PRO_BATCH_RECORD_ARCHIVE_FILE_STORAGE_UNAVAILABLE);
        }
        if (content == null || !Objects.equals(archive.getSha256(), sha256(content))) {
            recordDownloadFailure(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_CHECKSUM_MISMATCH);
            throw exception(PRO_BATCH_RECORD_ARCHIVE_CHECKSUM_MISMATCH);
        }
        recordEvent(archive.getId(), archive.getExecutionId(), EVENT_DOWNLOAD_SUCCESS, actorId,
                "archive downloaded: fileSize=" + content.length, null);
        MesProBatchRecordExecutionArchiveDownloadRespVO respVO = new MesProBatchRecordExecutionArchiveDownloadRespVO();
        respVO.setFileName(archive.getFileName());
        respVO.setContentType(archive.getContentType());
        respVO.setFileSize(archive.getFileSize());
        respVO.setSha256(archive.getSha256());
        respVO.setApprovalSnapshotId(archive.getApprovalSnapshotId());
        respVO.setApprovalSnapshotHash(archive.getApprovalSnapshotHash());
        respVO.setContent(content);
        return respVO;
    }

    private MesProBatchRecordExecutionDO validateClosedExecution(Long executionId) {
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(executionId);
        if (execution == null) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_EXECUTION_NOT_EXISTS);
        }
        if (!Objects.equals(execution.getStatus(), 3) || execution.getApprovedAt() == null
                || execution.getClosedAt() == null || StrUtil.isBlank(execution.getProcessInstanceId())) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_EXECUTION_NOT_CLOSED);
        }
        MesProBatchRecordApprovalSnapshotDO snapshot = approvalSnapshotMapper.selectByExecutionId(executionId);
        if (snapshot == null || !"APPROVED".equals(snapshot.getApprovalStatus())
                || StrUtil.isBlank(snapshot.getProcessInstanceId())
                || !Objects.equals(snapshot.getProcessInstanceId(), execution.getProcessInstanceId())
                || snapshot.getClosedAt() == null || snapshot.getApprovedAt() == null) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_EXECUTION_NOT_CLOSED);
        }
        return execution;
    }

    private SourceData buildSourceData(MesProBatchRecordExecutionDO execution) {
        if (StrUtil.isBlank(execution.getExecutionSnapshotJson()) || StrUtil.isBlank(execution.getCellValuesJson())) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_MISSING);
        }
        JSONObject executionSnapshot;
        Object cellValues;
        try {
            executionSnapshot = JSON.parseObject(execution.getExecutionSnapshotJson());
            cellValues = JSON.parse(execution.getCellValuesJson());
        } catch (Exception ex) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_INVALID);
        }
        if (executionSnapshot == null || executionSnapshot.isEmpty() || cellValues == null) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_INVALID);
        }
        List<MesProBatchRecordExecutionSignatureDO> signatures = signatureMapper.selectList(
                new LambdaQueryWrapperX<MesProBatchRecordExecutionSignatureDO>()
                        .eq(MesProBatchRecordExecutionSignatureDO::getExecutionId, execution.getId())
                        .orderByDesc(MesProBatchRecordExecutionSignatureDO::getId));
        if (CollUtil.isEmpty(signatures)) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_INVALID);
        }
        boolean hasSubmitSignature = signatures.stream()
                .anyMatch(signature -> "SUBMIT".equals(signature.getActionType())
                        && Objects.equals(signature.getProcessInstanceId(), execution.getProcessInstanceId()));
        boolean hasApproveSignature = signatures.stream()
                .anyMatch(signature -> "APPROVE".equals(signature.getActionType())
                        && Objects.equals(signature.getProcessInstanceId(), execution.getProcessInstanceId()));
        if (!hasSubmitSignature || !hasApproveSignature) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_EXECUTION_NOT_CLOSED);
        }
        MesProBatchRecordApprovalSnapshotDO approvalSnapshot = approvalSnapshotMapper.selectByExecutionId(execution.getId());
        if (approvalSnapshot == null || approvalSnapshot.getId() == null
                || StrUtil.isBlank(approvalSnapshot.getSnapshotHash())
                || !"APPROVED".equals(approvalSnapshot.getApprovalStatus())
                || !Objects.equals(approvalSnapshot.getProcessInstanceId(), execution.getProcessInstanceId())) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_EXECUTION_NOT_CLOSED);
        }
        String domainTraceHash = requireLockedDomainTraceHash(approvalSnapshot);
        domainTraceService.verifyForArchive(execution.getId(), domainTraceHash);
        return new SourceData(execution, executionSnapshot, cellValues, signatures,
                sourceHashFromJson(execution.getExecutionSnapshotJson()),
                execution.getCellValuesHash(),
                execution.getFieldAuditRevision(),
                execution.getFieldAuditHeadHash(),
                sourceHashFromSignatures(signatures),
                approvalSnapshot.getId(),
                approvalSnapshot.getSnapshotHash());
    }

    private String requireLockedDomainTraceHash(MesProBatchRecordApprovalSnapshotDO snapshot) {
        JSONObject snapshotJson;
        try {
            snapshotJson = JSON.parseObject(snapshot.getSnapshotJson());
        } catch (RuntimeException ex) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_INVALID);
        }
        if (snapshotJson == null || snapshotJson.getLong("domainTraceSnapshotId") == null
                || StrUtil.isBlank(snapshotJson.getString("domainTraceHash"))
                || !DOMAIN_TRACE_STATUS_VERIFIED.equals(snapshotJson.getString("domainTraceStatus"))) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SNAPSHOT_INVALID);
        }
        return snapshotJson.getString("domainTraceHash");
    }

    private MesProBatchRecordExecutionArchiveDO createGeneratingArchive(MesProBatchRecordExecutionDO execution,
                                                                        String artifactType,
                                                                        SourceData sourceData,
                                                                        Long actorId,
                                                                        LocalDateTime generatedAt,
                                                                        Integer version,
                                                                        String comment) {
        MesProBatchRecordExecutionArchiveDO archive = MesProBatchRecordExecutionArchiveDO.builder()
                .executionId(execution.getId())
                .archiveCode(buildArchiveCode(execution.getId(), version, generatedAt))
                .archiveVersion(version)
                .artifactType(artifactType)
                .archiveStatus(ARCHIVE_STATUS_GENERATING)
                .executionSnapshotHash(sourceData.executionSnapshotHash)
                .cellValuesHash(sourceData.cellValuesHash)
                .fieldAuditRevision(sourceData.fieldAuditRevision)
                .fieldAuditHeadHash(sourceData.fieldAuditHeadHash)
                .signatureHash(sourceData.signatureHash)
                .approvalSnapshotId(sourceData.approvalSnapshotId)
                .approvalSnapshotHash(sourceData.approvalSnapshotHash)
                .generatedBy(actorId)
                .generatedAt(generatedAt)
                .remark(StrUtil.blankToDefault(StrUtil.trim(comment), null))
                .build();
        archiveMapper.insert(archive);
        return archive;
    }

    private MesProBatchRecordExecutionArchiveRenderer requireRendererWithFailureEvent(
            MesProBatchRecordExecutionArchiveDO archive, Long actorId, String artifactType) {
        try {
            return requireRenderer(artifactType);
        } catch (ServiceException ex) {
            markArchiveFailedAndRecordEvent(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_RENDERER_UNAVAILABLE);
            throw ex;
        }
    }

    private MesProBatchRecordExecutionArchiveRenderResult renderArchive(
            MesProBatchRecordExecutionArchiveDO archive, MesProBatchRecordExecutionArchiveRenderer renderer,
            SourceData sourceData, Long actorId, LocalDateTime generatedAt) {
        try {
            MesProBatchRecordExecutionArchiveRenderResult renderResult = renderer.render(MesProBatchRecordExecutionArchiveRenderContext.builder()
                    .execution(sourceData.execution)
                    .executionSnapshot(sourceData.executionSnapshot)
                    .cellValues(sourceData.cellValues)
                    .signatures(sourceData.signatures)
                    .executionSnapshotHash(sourceData.executionSnapshotHash)
                    .cellValuesHash(sourceData.cellValuesHash)
                    .fieldAuditRevision(sourceData.fieldAuditRevision)
                    .fieldAuditHeadHash(sourceData.fieldAuditHeadHash)
                    .signatureHash(sourceData.signatureHash)
                    .approvalSnapshotId(sourceData.approvalSnapshotId)
                    .approvalSnapshotHash(sourceData.approvalSnapshotHash)
                    .generatedBy(actorId)
                    .generatedAt(generatedAt)
                    .build());
            validateRenderResult(renderResult);
            return renderResult;
        } catch (Exception ex) {
            markArchiveFailedAndRecordEvent(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_RENDER_FAILED);
            throw exception(PRO_BATCH_RECORD_ARCHIVE_RENDER_FAILED);
        }
    }

    private void validateRenderResult(MesProBatchRecordExecutionArchiveRenderResult renderResult) {
        if (renderResult == null || renderResult.getContent() == null || renderResult.getContent().length == 0
                || StrUtil.isBlank(renderResult.getFileName()) || StrUtil.isBlank(renderResult.getContentType())
                || renderResult.getFileSize() == null || renderResult.getFileSize() <= 0
                || StrUtil.isBlank(renderResult.getSha256()) || StrUtil.isBlank(renderResult.getRenderSourceVersion())
                || !Objects.equals(renderResult.getSha256(), sha256(renderResult.getContent()))
                || !Objects.equals(renderResult.getFileSize(), (long) renderResult.getContent().length)) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_RENDER_FAILED);
        }
    }

    private Long persistArchiveFile(MesProBatchRecordExecutionArchiveDO archive, Long actorId,
                                    MesProBatchRecordExecutionArchiveRenderResult renderResult) {
        try {
            Long fileId = fileService.createFileAndReturnId(renderResult.getContent(), renderResult.getFileName(),
                    ARCHIVE_DIRECTORY, renderResult.getContentType());
            if (fileId == null) {
                markArchiveFailedAndRecordEvent(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_FILE_PERSIST_FAILED);
                throw exception(PRO_BATCH_RECORD_ARCHIVE_FILE_PERSIST_FAILED);
            }
            return fileId;
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            markArchiveFailedAndRecordEvent(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_FILE_PERSIST_FAILED);
            throw exception(PRO_BATCH_RECORD_ARCHIVE_FILE_PERSIST_FAILED);
        }
    }

    private Long recordSealSignature(MesProBatchRecordExecutionArchiveDO archive, Long actorId,
                                     String sealPassword, String comment) {
        try {
            Long signatureId = signatureService.recordArchiveSealSignature(archive.getExecutionId(), sealPassword, comment);
            if (signatureId == null) {
                markArchiveFailedAndRecordEvent(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_SEAL_SIGNATURE_FAILED);
                throw exception(PRO_BATCH_RECORD_ARCHIVE_SEAL_SIGNATURE_FAILED);
            }
            signatureService.bindSignatureFieldAuditEvidence(signatureId, archive.getExecutionId(),
                    archive.getFieldAuditRevision(), archive.getFieldAuditHeadHash(), archive.getCellValuesHash());
            return signatureId;
        } catch (ServiceException ex) {
            markArchiveFailedAndRecordEvent(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_SEAL_SIGNATURE_FAILED);
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SEAL_SIGNATURE_FAILED);
        } catch (Exception ex) {
            markArchiveFailedAndRecordEvent(archive, actorId, PRO_BATCH_RECORD_ARCHIVE_SEAL_SIGNATURE_FAILED);
            throw exception(PRO_BATCH_RECORD_ARCHIVE_SEAL_SIGNATURE_FAILED);
        }
    }

    private void deleteCreatedArchiveFile(Long fileId, RuntimeException sealFailure) {
        try {
            fileService.deleteFile(fileId);
        } catch (Exception cleanupFailure) {
            cleanupFailure.addSuppressed(sealFailure);
            if (cleanupFailure instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException(cleanupFailure.getMessage(), cleanupFailure);
        }
    }

    private List<Long> selectExecutionIdsForPageFilter(MesProBatchRecordExecutionArchivePageReqVO pageReqVO) {
        if (pageReqVO.getWorkOrderId() == null && StrUtil.isBlank(pageReqVO.getWorkOrderCode())
                && StrUtil.isBlank(pageReqVO.getBatchCode())) {
            return null;
        }
        return executionMapper.selectList(new LambdaQueryWrapperX<MesProBatchRecordExecutionDO>()
                        .eqIfPresent(MesProBatchRecordExecutionDO::getWorkOrderId, pageReqVO.getWorkOrderId())
                        .eqIfPresent(MesProBatchRecordExecutionDO::getWorkOrderCode, pageReqVO.getWorkOrderCode())
                        .likeIfPresent(MesProBatchRecordExecutionDO::getBatchCode, pageReqVO.getBatchCode()))
                .stream()
                .map(MesProBatchRecordExecutionDO::getId)
                .toList();
    }

    private MesProBatchRecordExecutionArchiveRespVO toRespVO(MesProBatchRecordExecutionArchiveDO archive,
                                                             Boolean created) {
        MesProBatchRecordExecutionArchiveRespVO respVO = new MesProBatchRecordExecutionArchiveRespVO();
        respVO.setId(archive.getId());
        respVO.setExecutionId(archive.getExecutionId());
        respVO.setArchiveCode(archive.getArchiveCode());
        respVO.setArchiveVersion(archive.getArchiveVersion());
        respVO.setArtifactType(archive.getArtifactType());
        respVO.setArchiveStatus(archive.getArchiveStatus());
        respVO.setFileId(archive.getFileId());
        respVO.setFileName(archive.getFileName());
        respVO.setContentType(archive.getContentType());
        respVO.setFileSize(archive.getFileSize());
        respVO.setSha256(archive.getSha256());
        respVO.setRenderSourceVersion(archive.getRenderSourceVersion());
        respVO.setExecutionSnapshotHash(archive.getExecutionSnapshotHash());
        respVO.setCellValuesHash(archive.getCellValuesHash());
        respVO.setFieldAuditRevision(archive.getFieldAuditRevision());
        respVO.setFieldAuditHeadHash(archive.getFieldAuditHeadHash());
        respVO.setSignatureHash(archive.getSignatureHash());
        respVO.setApprovalSnapshotId(archive.getApprovalSnapshotId());
        respVO.setApprovalSnapshotHash(archive.getApprovalSnapshotHash());
        respVO.setGeneratedBy(archive.getGeneratedBy());
        respVO.setGeneratedAt(archive.getGeneratedAt());
        respVO.setSealedBy(archive.getSealedBy());
        respVO.setSealedAt(archive.getSealedAt());
        respVO.setSealSignatureId(archive.getSealSignatureId());
        respVO.setFailureReason(archive.getFailureReason());
        respVO.setRemark(archive.getRemark());
        respVO.setCreated(created);
        return respVO;
    }

    private void recordDownloadFailure(MesProBatchRecordExecutionArchiveDO archive, Long actorId, ErrorCode errorCode) {
        recordEvent(archive.getId(), archive.getExecutionId(), EVENT_DOWNLOAD_FAILED, actorId,
                failureMessage(errorCode), null);
    }

    private void markArchiveFailedAndRecordEvent(MesProBatchRecordExecutionArchiveDO archive, Long actorId,
                                                 ErrorCode errorCode) {
        archive.setArchiveStatus(ARCHIVE_STATUS_FAILED)
                .setFailureReason(failureMessage(errorCode));
        archiveMapper.updateById(archive);
        recordEvent(archive.getId(), archive.getExecutionId(), EVENT_GENERATE_FAILED, actorId,
                failureMessage(errorCode), null);
    }

    private void recordEvent(Long archiveId, Long executionId, String eventType, Long actorId,
                             String message, String metadataJson) {
        archiveEventMapper.insert(MesProBatchRecordExecutionArchiveEventDO.builder()
                .archiveId(archiveId)
                .executionId(executionId)
                .eventType(eventType)
                .actorId(actorId)
                .eventTime(LocalDateTime.now())
                .message(message)
                .metadataJson(metadataJson)
                .build());
    }

    private String sourceHashFromJson(String json) {
        Object parsed = JSON.parse(json);
        if (parsed instanceof JSONObject jsonObject && jsonObject.containsKey("source")) {
            Object source = jsonObject.get("source");
            if (source != null) {
                return sha256(String.valueOf(source).getBytes(StandardCharsets.UTF_8));
            }
        }
        return sha256(json.getBytes(StandardCharsets.UTF_8));
    }

    private String sourceHashFromSignatures(List<MesProBatchRecordExecutionSignatureDO> signatures) {
        List<String> signatureProjections = signatures.stream()
                .filter(signature -> "SUBMIT".equals(signature.getActionType()) || "APPROVE".equals(signature.getActionType()))
                .sorted(Comparator.comparing(MesProBatchRecordExecutionSignatureDO::getSignedAt,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(MesProBatchRecordExecutionSignatureDO::getId,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::signatureProjection)
                .toList();
        return sha256(String.join("\n", signatureProjections).getBytes(StandardCharsets.UTF_8));
    }

    private String signatureProjection(MesProBatchRecordExecutionSignatureDO signature) {
        return "id=" + value(signature.getId())
                + "|executionId=" + value(signature.getExecutionId())
                + "|actionType=" + value(signature.getActionType())
                + "|actorId=" + value(signature.getActorId())
                + "|processInstanceId=" + value(signature.getProcessInstanceId())
                + "|bpmTaskId=" + value(signature.getBpmTaskId())
                + "|fieldAuditRevision=" + value(signature.getFieldAuditRevision())
                + "|fieldAuditHeadHash=" + value(signature.getFieldAuditHeadHash())
                + "|cellValuesHash=" + value(signature.getCellValuesHash())
                + "|signedAt=" + value(signature.getSignedAt())
                + "|reason=" + value(signature.getReason())
                + "|comment=" + value(signature.getComment());
    }

    private String value(Object value) {
        return Objects.toString(value, "");
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 calculation failed", ex);
        }
    }

    private String buildArchiveCode(Long executionId, Integer version, LocalDateTime generatedAt) {
        return "EDHRA-" + generatedAt.format(ARCHIVE_CODE_TIME_FORMATTER) + "-" + executionId + "-V" + version;
    }

    private String failureMessage(ErrorCode errorCode) {
        return "errorCode=" + errorCode.getCode() + ", message=" + errorCode.getMsg();
    }

    private MesProBatchRecordExecutionArchiveRenderer requireRenderer(String artifactType) {
        if (renderers == null || renderers.isEmpty()) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_RENDERER_UNAVAILABLE);
        }
        return renderers.stream()
                .filter(renderer -> artifactType.equalsIgnoreCase(renderer.getArtifactType()))
                .findFirst()
                .orElseThrow(() -> exception(PRO_BATCH_RECORD_ARCHIVE_RENDERER_UNAVAILABLE));
    }

    private String normalizeArtifactType(String artifactType) {
        String normalized = StrUtil.trim(artifactType).toUpperCase(Locale.ROOT);
        if (!ARTIFACT_TYPE_PDF.equals(normalized) && !ARTIFACT_TYPE_EXCEL.equals(normalized)) {
            throw exception(PRO_BATCH_RECORD_ARCHIVE_TYPE_UNSUPPORTED);
        }
        return normalized;
    }

    private String normalizeOptionalArtifactType(String artifactType) {
        if (StrUtil.isBlank(artifactType)) {
            return null;
        }
        return normalizeArtifactType(artifactType);
    }

    private record SourceData(MesProBatchRecordExecutionDO execution,
                              JSONObject executionSnapshot,
                              Object cellValues,
                              List<MesProBatchRecordExecutionSignatureDO> signatures,
                              String executionSnapshotHash,
                              String cellValuesHash,
                              Long fieldAuditRevision,
                              String fieldAuditHeadHash,
                              String signatureHash,
                              Long approvalSnapshotId,
                              String approvalSnapshotHash) {
    }
}
