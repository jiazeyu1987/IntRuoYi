package cn.iocoder.yudao.module.dcc.signature.governance;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.SignatureGovernanceController;
import cn.iocoder.yudao.module.dcc.signature.core.SignatureGovernanceModuleCode;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvBlocker;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvBlockerCode;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvPackageStatus;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvReleaseGateResult;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvReleaseGateStatus;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvService;
import cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvServiceImpl;
import cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionBlocker;
import cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionBlockerCode;
import cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionPrecheckResult;
import cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionService;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewBatchEvaluation;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewBlocker;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewBlockerCode;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewService;
import cn.iocoder.yudao.module.dcc.signature.service.review.SignatureGovernanceReviewServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SignatureGovernanceControllerTest extends BaseMockitoUnitTest {

    @Mock
    private SignatureGovernanceRetentionService retentionService;
    @Mock
    private SignatureGovernanceReviewService reviewService;
    @Mock
    private SignatureGovernanceCsvService csvService;
    @InjectMocks
    private SignatureGovernanceController controller;

    @Test
    void retentionPrecheck_mapsRequestToServiceAndReturnsTypedBlockers() {
        when(retentionService.precheck(any())).thenReturn(SignatureGovernanceRetentionPrecheckResult.blocked(List.of(
                new SignatureGovernanceRetentionBlocker(
                        SignatureGovernanceRetentionBlockerCode.OBJECT_LOCK_MISSING,
                        "Object Lock is missing",
                        "Retention cannot be enabled"))));

        SignatureGovernanceController.RetentionPrecheckReqVO reqVO =
                new SignatureGovernanceController.RetentionPrecheckReqVO();
        reqVO.setEndpoint("https://minio.test.local");
        reqVO.setBucketName("dcc-signatures");
        reqVO.setObjectLockEnabled(false);
        reqVO.setVersioningEnabled(true);
        reqVO.setDefaultRetentionEnabled(true);
        reqVO.setRetentionMode("COMPLIANCE");
        reqVO.setPermissionsVerified(true);
        reqVO.setOwnerUserId(101L);
        reqVO.setSampleDccSignatureId(710088L);
        reqVO.setSampleEdhrArchiveId(810099L);

        CommonResult<SignatureGovernanceController.RetentionPrecheckRespVO> result =
                controller.precheckRetention(reqVO);

        assertEquals("BLOCKED", result.getData().getStatus());
        assertEquals("OBJECT_LOCK_MISSING", result.getData().getBlockers().get(0).getCode());
        assertNull(result.getData().getReceiptId());
        ArgumentCaptor<?> commandCaptor = ArgumentCaptor.forClass(Object.class);
        verify(retentionService).precheck((cn.iocoder.yudao.module.dcc.signature.service.retention.SignatureGovernanceRetentionPrecheckCommand) commandCaptor.capture());
        Object command = commandCaptor.getValue();
        assertNotNull(command);
    }

    @Test
    void createPeriodicReviewBatch_returnsBlockedSnapshotPrerequisites() {
        when(reviewService.createBatch(any())).thenReturn(SignatureGovernanceReviewBatchEvaluation.blocked(List.of(
                SignatureGovernanceReviewBlocker.of(
                        SignatureGovernanceReviewBlockerCode.REVIEW_OWNER_MISSING,
                        "Review owner is missing",
                        "Batch cannot be created"))));

        SignatureGovernanceController.ReviewBatchCreateReqVO reqVO =
                new SignatureGovernanceController.ReviewBatchCreateReqVO();
        reqVO.setPeriodCode("2026-Q2");
        reqVO.setRuleVersion("review-rule-v1");
        reqVO.setScopeModules(List.of("DCC", "EDHR"));
        reqVO.setPermittedModules(List.of("DCC"));
        reqVO.setReviewSignatureStrategyConfigured(false);

        CommonResult<SignatureGovernanceController.ReviewBatchRespVO> result =
                controller.createReviewBatch(reqVO);

        assertEquals("BLOCKED", result.getData().getStatus());
        assertEquals("REVIEW_OWNER_MISSING", result.getData().getBlockers().get(0).getCode());
        verify(reviewService).createBatch(any());
    }

    @Test
    void evaluateCsvReleaseGate_keepsQaApprovalSeparateFromEngineeringVerification() {
        when(csvService.evaluateReleaseGate(any())).thenReturn(new SignatureGovernanceCsvReleaseGateResult(
                "release-20260528",
                SignatureGovernanceCsvReleaseGateStatus.BLOCKED,
                new cn.iocoder.yudao.module.dcc.signature.service.csv.SignatureGovernanceCsvPackageResult(
                        "release-20260528",
                        SignatureGovernanceCsvPackageStatus.BLOCKED,
                        Set.of(),
                        List.of(),
                        true,
                        false,
                        List.of(SignatureGovernanceCsvBlocker.of(
                                SignatureGovernanceCsvBlockerCode.QA_APPROVAL_MISSING,
                                "QA approval is missing",
                                "Release gate remains blocked"))),
                true,
                false,
                List.of(SignatureGovernanceCsvBlocker.of(
                        SignatureGovernanceCsvBlockerCode.QA_APPROVAL_MISSING,
                        "QA approval is missing",
                        "Release gate remains blocked"))));

        SignatureGovernanceController.CsvReleaseGateReqVO reqVO =
                new SignatureGovernanceController.CsvReleaseGateReqVO();
        reqVO.setQualityOwner("qa-owner-1");
        reqVO.setEngineeringVerificationPassed(true);

        CommonResult<SignatureGovernanceController.CsvReleaseGateRespVO> result =
                controller.evaluateCsvReleaseGate("release-20260528", reqVO);

        assertEquals("BLOCKED", result.getData().getStatus());
        assertTrue(result.getData().getEngineeringVerificationPassed());
        assertEquals(Boolean.FALSE, result.getData().getQaApproved());
        assertEquals("QA_APPROVAL_MISSING", result.getData().getBlockers().get(0).getCode());
        verify(csvService).evaluateReleaseGate(any());
    }

    @Test
    void currentPolicy_returnsExplicitMissingSourceBlockerWithoutDefaultCompliance() {
        CommonResult<SignatureGovernanceController.PolicyCurrentRespVO> result = controller.getCurrentPolicy();

        assertEquals("BLOCKED", result.getData().getStatus());
        assertEquals(SignatureGovernanceModuleCode.DCC.name(), result.getData().getModules().get(0));
        assertEquals("POLICY_SOURCE_MISSING", result.getData().getBlockers().get(0).getCode());
    }

    @Test
    void endpointsExposeGovernanceRoutesAndPermissions() {
        assertEndpoint(PostMapping.class, "/signature-governance/retention/precheck",
                "signature-governance:retention:query");
        assertEndpoint(PostMapping.class, "/signature-governance/periodic-review/batches",
                "signature-governance:periodic-review:manage");
        assertEndpoint(PostMapping.class, "/signature-governance/csv/packages/{releaseId}/release-gate",
                "signature-governance:csv-package:manage");
        assertEndpoint(GetMapping.class, "/signature-governance/policies/current",
                "signature-governance:policy:query");
    }

    @Test
    void controllerDependenciesAreRegisteredAsSpringServices() {
        assertTrue(SignatureGovernanceReviewServiceImpl.class.isAnnotationPresent(Service.class));
        assertTrue(SignatureGovernanceCsvServiceImpl.class.isAnnotationPresent(Service.class));
    }

    private void assertEndpoint(Class<? extends Annotation> mappingAnnotationType, String fullPath,
                                String permission) {
        Method method = Arrays.stream(SignatureGovernanceController.class.getDeclaredMethods())
                .filter(candidate -> candidate.isAnnotationPresent(mappingAnnotationType))
                .filter(candidate -> hasFullMappingPath(candidate.getAnnotation(mappingAnnotationType), fullPath))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing endpoint mapping: " + fullPath));
        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertTrue(preAuthorize.value().contains(permission));
    }

    private boolean hasFullMappingPath(Annotation methodMapping, String expectedFullPath) {
        return classPrefixes().flatMap(prefix -> annotationPaths(methodMapping)
                        .map(methodPath -> normalizePath(prefix + "/" + methodPath)))
                .anyMatch(expectedFullPath::equals);
    }

    private Stream<String> classPrefixes() {
        RequestMapping requestMapping = SignatureGovernanceController.class.getAnnotation(RequestMapping.class);
        if (requestMapping == null) {
            return Stream.of("");
        }
        return Stream.concat(Arrays.stream(requestMapping.value()), Arrays.stream(requestMapping.path())).distinct();
    }

    private Stream<String> annotationPaths(Annotation annotation) {
        try {
            String[] value = (String[]) annotation.annotationType().getMethod("value").invoke(annotation);
            String[] path = (String[]) annotation.annotationType().getMethod("path").invoke(annotation);
            return Stream.concat(Arrays.stream(value), Arrays.stream(path)).distinct();
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Cannot inspect endpoint mapping annotation", ex);
        }
    }

    private static String normalizePath(String value) {
        return value.replaceAll("/+", "/").replaceAll("/$", "");
    }
}
