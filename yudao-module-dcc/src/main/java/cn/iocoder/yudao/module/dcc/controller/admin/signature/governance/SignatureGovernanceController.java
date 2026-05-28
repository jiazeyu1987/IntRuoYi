package cn.iocoder.yudao.module.dcc.controller.admin.signature.governance;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.dcc.signature.core.SignatureGovernanceModuleCode;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvChangeControl;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvMaterial;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvMaterialStatus;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvMaterialType;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvPackageCommand;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvQaApproval;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvReleaseGateCommand;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvReleaseGateResult;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvService;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvTraceRelation;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvTrainingRecord;
import cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionPrecheckCommand;
import cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionPrecheckResult;
import cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionService;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewBatchCommand;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewBatchEvaluation;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewFindingCode;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewService;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewSourceProjection;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 电子签名治理")
@RestController
@RequestMapping("/signature-governance")
@Validated
public class SignatureGovernanceController {

    @Resource
    private SignatureGovernanceRetentionService retentionService;
    @Resource
    private SignatureGovernanceReviewService reviewService;
    @Resource
    private SignatureGovernanceCsvService csvService;

    @PostMapping("/retention/precheck")
    @Operation(summary = "执行电子签名留存预检")
    @PreAuthorize("@ss.hasPermission('signature-governance:retention:query')")
    public CommonResult<RetentionPrecheckRespVO> precheckRetention(
            @Valid @RequestBody RetentionPrecheckReqVO reqVO) {
        return success(RetentionPrecheckRespVO.of(retentionService.precheck(reqVO.toCommand())));
    }

    @PostMapping("/periodic-review/batches")
    @Operation(summary = "创建电子签名周期审阅批次")
    @PreAuthorize("@ss.hasPermission('signature-governance:periodic-review:manage')")
    public CommonResult<ReviewBatchRespVO> createReviewBatch(
            @Valid @RequestBody ReviewBatchCreateReqVO reqVO) {
        return success(ReviewBatchRespVO.of(reviewService.createBatch(reqVO.toCommand())));
    }

    @PostMapping("/csv/packages/{releaseId}/release-gate")
    @Operation(summary = "评估电子签名 CSV 质量包发布门禁")
    @PreAuthorize("@ss.hasPermission('signature-governance:csv-package:manage')")
    public CommonResult<CsvReleaseGateRespVO> evaluateCsvReleaseGate(
            @PathVariable("releaseId") String releaseId,
            @Valid @RequestBody CsvReleaseGateReqVO reqVO) {
        return success(CsvReleaseGateRespVO.of(csvService.evaluateReleaseGate(reqVO.toCommand(releaseId))));
    }

    @GetMapping("/policies/current")
    @Operation(summary = "获取当前电子签名统一策略状态")
    @PreAuthorize("@ss.hasPermission('signature-governance:policy:query')")
    public CommonResult<PolicyCurrentRespVO> getCurrentPolicy() {
        return success(PolicyCurrentRespVO.blocked());
    }

    @Data
    public static class RetentionPrecheckReqVO {

        @NotBlank
        private String endpoint;
        @NotBlank
        private String bucketName;
        private Boolean objectLockEnabled;
        private Boolean versioningEnabled;
        private Boolean defaultRetentionEnabled;
        private String retentionMode;
        private Boolean permissionsVerified;
        private Long ownerUserId;
        private Long sampleDccSignatureId;
        private Long sampleEdhrArchiveId;

        private SignatureGovernanceRetentionPrecheckCommand toCommand() {
            return new SignatureGovernanceRetentionPrecheckCommand(endpoint, bucketName,
                    Boolean.TRUE.equals(objectLockEnabled), Boolean.TRUE.equals(versioningEnabled),
                    Boolean.TRUE.equals(defaultRetentionEnabled), retentionMode,
                    Boolean.TRUE.equals(permissionsVerified), ownerUserId, sampleDccSignatureId,
                    sampleEdhrArchiveId);
        }
    }

    @Data
    public static class RetentionPrecheckRespVO {

        private String status;
        private Boolean ready;
        private String receiptId;
        private List<BlockerRespVO> blockers;

        private static RetentionPrecheckRespVO of(SignatureGovernanceRetentionPrecheckResult result) {
            RetentionPrecheckRespVO respVO = new RetentionPrecheckRespVO();
            respVO.setStatus(result.getStatus().name());
            respVO.setReady(result.isReady());
            respVO.setReceiptId(result.getReceiptId().orElse(null));
            respVO.setBlockers(result.getBlockers().stream()
                    .map(blocker -> BlockerRespVO.of(blocker.getCode().name(), blocker.getMessage(),
                            blocker.getImpact()))
                    .toList());
            return respVO;
        }
    }

    @Data
    public static class ReviewBatchCreateReqVO {

        private String reviewOwner;
        private String periodCode;
        private String ruleVersion;
        private LocalDate dueDate;
        private String reason;
        private List<String> scopeModules;
        private List<String> permittedModules;
        private List<ReviewProjectionReqVO> projections;
        private Boolean reviewSignatureStrategyConfigured;

        private SignatureGovernanceReviewBatchCommand toCommand() {
            return new SignatureGovernanceReviewBatchCommand(reviewOwner, periodCode, ruleVersion, dueDate,
                    reason, toModules(scopeModules), toModules(permittedModules),
                    projections == null ? List.of() : projections.stream().map(ReviewProjectionReqVO::toProjection)
                            .toList(),
                    Boolean.TRUE.equals(reviewSignatureStrategyConfigured));
        }
    }

    @Data
    public static class ReviewProjectionReqVO {

        private String moduleCode;
        private String sourceTable;
        private String sourceId;
        private String sourceHash;
        private String actionCode;
        private String meaningCode;
        private String findingCode;

        private SignatureGovernanceReviewSourceProjection toProjection() {
            return new SignatureGovernanceReviewSourceProjection(toModule(moduleCode), sourceTable, sourceId,
                    sourceHash, actionCode, meaningCode, SignatureGovernanceReviewFindingCode.valueOf(findingCode));
        }
    }

    @Data
    public static class ReviewBatchRespVO {

        private String status;
        private Boolean collectable;
        private String batchId;
        private String snapshotHash;
        private List<BlockerRespVO> blockers;
        private List<ReviewSnapshotItemRespVO> snapshotItems;

        private static ReviewBatchRespVO of(SignatureGovernanceReviewBatchEvaluation result) {
            ReviewBatchRespVO respVO = new ReviewBatchRespVO();
            respVO.setStatus(result.status().name());
            respVO.setCollectable(result.collectable());
            respVO.setBatchId(result.batchId());
            respVO.setSnapshotHash(result.snapshotHash());
            respVO.setBlockers(result.blockers().stream()
                    .map(blocker -> BlockerRespVO.of(blocker.code().name(), blocker.message(), blocker.impact()))
                    .toList());
            respVO.setSnapshotItems(result.snapshotItems().stream()
                    .map(item -> new ReviewSnapshotItemRespVO(item.moduleCode().name(), item.sourceRef(),
                            item.findingCode().name()))
                    .toList());
            return respVO;
        }
    }

    public record ReviewSnapshotItemRespVO(String moduleCode, String sourceRef, String findingCode) {
    }

    @Data
    public static class CsvReleaseGateReqVO {

        private String qualityOwner;
        private List<CsvMaterialReqVO> materials;
        private List<CsvTraceRelationReqVO> traceRelations;
        private List<CsvTrainingRecordReqVO> trainingRecords;
        private List<CsvChangeControlReqVO> changeControls;
        private CsvQaApprovalReqVO qaApproval;
        private String recoveryEvidenceRef;
        private Boolean engineeringVerificationPassed;

        private SignatureGovernanceCsvReleaseGateCommand toCommand(String releaseId) {
            SignatureGovernanceCsvPackageCommand packageCommand = new SignatureGovernanceCsvPackageCommand(
                    releaseId,
                    qualityOwner,
                    materials == null ? List.of() : materials.stream().map(CsvMaterialReqVO::toMaterial).toList(),
                    traceRelations == null ? List.of()
                            : traceRelations.stream().map(CsvTraceRelationReqVO::toTraceRelation).toList(),
                    trainingRecords == null ? List.of()
                            : trainingRecords.stream().map(CsvTrainingRecordReqVO::toTrainingRecord).toList(),
                    changeControls == null ? List.of()
                            : changeControls.stream().map(CsvChangeControlReqVO::toChangeControl).toList(),
                    qaApproval == null ? null : qaApproval.toQaApproval(),
                    recoveryEvidenceRef,
                    Boolean.TRUE.equals(engineeringVerificationPassed));
            return new SignatureGovernanceCsvReleaseGateCommand(releaseId, packageCommand);
        }
    }

    @Data
    public static class CsvMaterialReqVO {

        private String type;
        private String documentId;
        private String version;
        private String status;
        private String owner;
        private List<String> reviewers;
        private List<String> approvers;
        private String sourceEvidence;
        private String changeControlId;
        private String signatureMeaning;

        private SignatureGovernanceCsvMaterial toMaterial() {
            return new SignatureGovernanceCsvMaterial(SignatureGovernanceCsvMaterialType.valueOf(type),
                    documentId, version, SignatureGovernanceCsvMaterialStatus.valueOf(status), owner,
                    reviewers == null ? List.of() : reviewers,
                    approvers == null ? List.of() : approvers,
                    sourceEvidence, changeControlId, signatureMeaning);
        }
    }

    @Data
    public static class CsvTraceRelationReqVO {

        private String requirementRef;
        private String designRef;
        private String testRef;
        private String evidenceRef;
        private String owner;
        private String status;
        private String blockerRef;
        private String qualityApprovalRef;

        private SignatureGovernanceCsvTraceRelation toTraceRelation() {
            return new SignatureGovernanceCsvTraceRelation(requirementRef, designRef, testRef, evidenceRef,
                    owner, SignatureGovernanceCsvMaterialStatus.valueOf(status), blockerRef, qualityApprovalRef);
        }
    }

    @Data
    public static class CsvTrainingRecordReqVO {

        private String trainingId;
        private String userId;
        private String sopDocumentId;
        private String evidenceRef;
        private Boolean effective;

        private SignatureGovernanceCsvTrainingRecord toTrainingRecord() {
            return new SignatureGovernanceCsvTrainingRecord(trainingId, userId, sopDocumentId, evidenceRef,
                    Boolean.TRUE.equals(effective));
        }
    }

    @Data
    public static class CsvChangeControlReqVO {

        private String changeControlId;
        private String status;
        private String evidenceRef;

        private SignatureGovernanceCsvChangeControl toChangeControl() {
            return new SignatureGovernanceCsvChangeControl(changeControlId,
                    SignatureGovernanceCsvMaterialStatus.valueOf(status), evidenceRef);
        }
    }

    @Data
    public static class CsvQaApprovalReqVO {

        private String approvalRef;
        private String approver;
        private String status;
        private String signatureEvidenceRef;

        private SignatureGovernanceCsvQaApproval toQaApproval() {
            return new SignatureGovernanceCsvQaApproval(approvalRef, approver,
                    SignatureGovernanceCsvMaterialStatus.valueOf(status), signatureEvidenceRef);
        }
    }

    @Data
    public static class CsvReleaseGateRespVO {

        private String status;
        private Boolean engineeringVerificationPassed;
        private Boolean qaApproved;
        private List<BlockerRespVO> blockers;

        private static CsvReleaseGateRespVO of(SignatureGovernanceCsvReleaseGateResult result) {
            CsvReleaseGateRespVO respVO = new CsvReleaseGateRespVO();
            respVO.setStatus(result.status().name());
            respVO.setEngineeringVerificationPassed(result.engineeringVerificationPassed());
            respVO.setQaApproved(result.qaApproved());
            respVO.setBlockers(result.blockers().stream()
                    .map(blocker -> BlockerRespVO.of(blocker.code().name(), blocker.message(), blocker.impact()))
                    .toList());
            return respVO;
        }
    }

    @Data
    public static class PolicyCurrentRespVO {

        private String status;
        private List<String> modules;
        private List<BlockerRespVO> blockers;

        private static PolicyCurrentRespVO blocked() {
            PolicyCurrentRespVO respVO = new PolicyCurrentRespVO();
            respVO.setStatus("BLOCKED");
            respVO.setModules(List.of(SignatureGovernanceModuleCode.DCC.name(),
                    SignatureGovernanceModuleCode.EDHR.name(),
                    SignatureGovernanceModuleCode.SHOWROOM.name(),
                    SignatureGovernanceModuleCode.INTAUTH.name()));
            respVO.setBlockers(List.of(BlockerRespVO.of("POLICY_SOURCE_MISSING",
                    "Signature governance authoritative policy source is not configured",
                    "Production signing cannot switch to the unified policy until the source is approved")));
            return respVO;
        }
    }

    @Data
    public static class BlockerRespVO {

        private String code;
        private String message;
        private String impact;

        private static BlockerRespVO of(String code, String message, String impact) {
            BlockerRespVO respVO = new BlockerRespVO();
            respVO.setCode(code);
            respVO.setMessage(message);
            respVO.setImpact(impact);
            return respVO;
        }
    }

    private static Set<SignatureGovernanceModuleCode> toModules(List<String> moduleCodes) {
        if (moduleCodes == null || moduleCodes.isEmpty()) {
            return Set.of();
        }
        return moduleCodes.stream().map(SignatureGovernanceController::toModule).collect(java.util.stream.Collectors.toSet());
    }

    private static SignatureGovernanceModuleCode toModule(String moduleCode) {
        return SignatureGovernanceModuleCode.valueOf(moduleCode);
    }
}
