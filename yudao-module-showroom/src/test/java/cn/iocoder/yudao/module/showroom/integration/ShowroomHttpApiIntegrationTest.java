package cn.iocoder.yudao.module.showroom.integration;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetDraftCommand;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetFiles;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPersistentPreviewAssetService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetTargetType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomApprovalDetail;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomPersistentWorkflowService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import({
        ShowroomAdminController.class,
        ShowroomDisplayController.class,
        ShowroomApiRuntime.class,
        ShowroomPersistentContentService.class,
        ShowroomPersistentNarrationService.class,
        ShowroomPersistentPreviewAssetService.class,
        ShowroomPersistentWorkflowService.class,
        ShowroomWorkflowFacade.class
})
class ShowroomHttpApiIntegrationTest extends BaseDbUnitTest {

    @Resource
    private ShowroomAdminController adminController;

    @Resource
    private ShowroomPersistentContentService contentService;

    @Resource
    private ShowroomDisplayController displayController;

    @Resource
    private ShowroomPersistentPreviewAssetService previewAssetService;

    @Test
    void controllersShouldExposeRealAdminAndDisplayRoutes() {
        assertTrue(ShowroomAdminController.class.isAnnotationPresent(RestController.class));
        assertTrue(ShowroomDisplayController.class.isAnnotationPresent(RestController.class));
        assertEquals("/showroom", ShowroomAdminController.class.getAnnotation(RequestMapping.class).value()[0]);
        assertEquals("/showroom/display",
                ShowroomDisplayController.class.getAnnotation(RequestMapping.class).value()[0]);
    }

    @Test
    void approvalGetShouldReturnDiffRichDetailInsteadOfBareRequest() {
        var liveRevision = publishBaselineProduct();
        var draftRevision = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 V2", "Introducer Sheath Set",
                Map.of("target_market", "新市场", "registration_certificate", "注册证 V2")));

        var submitted = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                draftRevision.productId(), draftRevision.revisionId(),
                List.of("name_cn", "target_market", "registration_certificate"),
                "product", 100L, 8L, 200L, 300L)).getCheckedData();

        ShowroomApprovalDetail detail = adminController.getApproval(submitted.changeRequestId()).getCheckedData();

        assertEquals(submitted.changeRequestId(), detail.changeRequest().changeRequestId());
        assertEquals("PENDING_SUPERVISOR_REVIEW", detail.changeRequest().status());
        assertEquals("CONTENT_UPDATE", detail.changeRequest().requestType());
        assertEquals("MANUAL", detail.changeRequest().submissionSource());
        assertEquals(3, detail.fieldDiffs().size());
        assertEquals("PENDING", detail.fieldDiffs().get(0).approvalStatus());
        assertEquals(liveRevision.revisionId(), detail.targetPreview().liveRevisionId());
        assertEquals(draftRevision.revisionId(), detail.targetPreview().targetRevisionId());
        assertEquals("导管鞘组 V1", detail.targetPreview().liveFields().get("name_cn"));
        assertEquals("导管鞘组 V2", detail.targetPreview().targetFields().get("name_cn"));
        assertTrue(detail.versionDiffs().stream().anyMatch(audit -> "name_cn".equals(audit.fieldCode())));
    }

    @Test
    void approvalRejectAndPublishEndpointsShouldPersistWorkflowState() {
        var liveRevision = publishBaselineProduct();

        var rejectDraft = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Reject", "Introducer Sheath Set",
                Map.of("target_market", "驳回市场")));
        var rejectRequest = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                rejectDraft.productId(), rejectDraft.revisionId(), List.of("name_cn"),
                "product", 100L, 8L, 200L, 300L)).getCheckedData();
        var supervisorRejected = adminController.supervisorReject(
                new ShowroomAdminController.ApprovalRejectReqVO(
                        rejectRequest.changeRequestId(), 200L, "主管驳回")).getCheckedData();
        assertEquals("REJECTED", supervisorRejected.status());
        assertEquals("主管驳回", supervisorRejected.rejectionReason());
        assertEquals(liveRevision.revisionId(),
                contentService.requireCurrentProductRevision(liveRevision.productId()).revisionId());

        var gaoxinRejectDraft = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Gaoxin Reject", "Introducer Sheath Set",
                Map.of("target_market", "高新驳回市场")));
        var gaoxinRejectRequest = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                gaoxinRejectDraft.productId(), gaoxinRejectDraft.revisionId(), List.of("target_market"),
                "product", 100L, 8L, 200L, 300L)).getCheckedData();
        adminController.supervisorApprove(new ShowroomAdminController.ApprovalActionReqVO(
                gaoxinRejectRequest.changeRequestId(), 200L));
        var gaoxinRejected = adminController.gaoxinReject(new ShowroomAdminController.ApprovalRejectReqVO(
                gaoxinRejectRequest.changeRequestId(), 300L, "高新驳回")).getCheckedData();
        assertEquals("REJECTED", gaoxinRejected.status());
        assertEquals("高新驳回", gaoxinRejected.rejectionReason());
        assertEquals(liveRevision.revisionId(),
                contentService.requireCurrentProductRevision(liveRevision.productId()).revisionId());

        var publishDraft = contentService.saveProductDraft(new ShowroomProductDraft(
                liveRevision.productId(), "YT-GW-001", "导管鞘组 Publish", "Introducer Sheath Set",
                Map.of("target_market", "已发布市场")));
        var publishRequest = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                publishDraft.productId(), publishDraft.revisionId(), List.of("name_cn", "target_market"),
                "product", 100L, 8L, 200L, 300L)).getCheckedData();
        adminController.supervisorApprove(new ShowroomAdminController.ApprovalActionReqVO(
                publishRequest.changeRequestId(), 200L));
        var published = adminController.gaoxinApprove(new ShowroomAdminController.ApprovalActionReqVO(
                publishRequest.changeRequestId(), 300L)).getCheckedData();

        assertEquals("PUBLISHED", published.status());
        assertEquals(publishDraft.revisionId(),
                contentService.requireCurrentProductRevision(liveRevision.productId()).revisionId());
        assertFalse(contentService.versionAudits("PRODUCT", liveRevision.productId()).isEmpty());
        assertTrue(contentService.versionAudits("PRODUCT", liveRevision.productId()).stream()
                .anyMatch(audit -> "target_market".equals(audit.fieldCode())));
    }

    @Test
    void narrationGetAndDisplayPayloadShouldExposePersistedLiveAssets() {
        var liveRevision = publishBaselineProduct();
        var narrationDraft = adminController.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", liveRevision.productId(), liveRevision.revisionId(), "PUBLIC", "ZH",
                "产品中文讲解", 9001L, 66, true)).getCheckedData();
        adminController.submitNarration(new ShowroomAdminController.NarrationSubmitReqVO(
                narrationDraft.id(), 200L, 300L));

        var previewDraft = previewAssetService.bindStaticPreviewAssets(new ShowroomPreviewAssetDraftCommand(
                ShowroomPreviewAssetTargetType.PRODUCT, liveRevision.productId(), liveRevision.revisionId(),
                new ShowroomPreviewAssetFiles(99001L, 99002L, 99003L)));
        previewAssetService.publish(previewAssetService.gaoxinApprove(
                previewAssetService.supervisorApprove(previewAssetService.submit(previewDraft.id()).id(), 200L).id(),
                300L).id());

        var hall = adminController.createHall(new ShowroomAdminController.HallSaveReqVO(
                "cardiology", "心内介入类", "心内介入产品展厅")).getCheckedData();
        adminController.updateHallProductMapping(new ShowroomAdminController.HallMappingReqVO(
                hall.hallId(), List.of(new ShowroomAdminController.HallProductMappingReqVO(
                liveRevision.productId(), 1))));

        var narration = adminController.getNarration("PRODUCT", liveRevision.productId(), "PUBLIC", "ZH")
                .getCheckedData();
        assertEquals("产品中文讲解", narration.scriptText());
        assertTrue(narration.audioFileId() != null);

        var displayProduct = displayController.getProduct(liveRevision.productId()).getCheckedData();
        assertEquals("/infra/file/get?id=99001", displayProduct.productCard().previewImageUrl());

        var displayHall = displayController.getHall(hall.hallId()).getCheckedData();
        assertEquals("/infra/file/get?id=99001", displayHall.productCards().get(0).previewImageUrl());
    }

    private cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision publishBaselineProduct() {
        var baseline = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "YT-GW-001", "导管鞘组 V1", "Introducer Sheath Set",
                Map.of("target_market", "旧市场", "registration_certificate", "注册证 V1")));
        return contentService.publishProductRevision(baseline.revisionId(), 901L);
    }

}
