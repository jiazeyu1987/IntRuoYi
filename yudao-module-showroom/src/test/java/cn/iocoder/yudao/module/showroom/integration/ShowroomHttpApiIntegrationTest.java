package cn.iocoder.yudao.module.showroom.integration;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPersistentPreviewAssetService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetDraftCommand;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetFiles;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetTargetType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCommentAnchorType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudienceType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudioDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationKey;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationTargetType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomApprovalDetail;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomPersistentWorkflowService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.notify.NotifyTemplateDO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.UserRoleDO;
import cn.iocoder.yudao.module.system.dal.mysql.dept.DeptMapper;
import cn.iocoder.yudao.module.system.dal.mysql.notify.NotifyMessageMapper;
import cn.iocoder.yudao.module.system.dal.mysql.notify.NotifyTemplateMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.UserRoleMapper;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import cn.iocoder.yudao.module.system.service.notify.NotifyMessageServiceImpl;
import cn.iocoder.yudao.module.system.service.notify.NotifySendServiceImpl;
import cn.iocoder.yudao.module.system.service.notify.NotifyTemplateServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.enums.CommonStatusEnum.ENABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Import({
        ShowroomAdminController.class,
        ShowroomDisplayController.class,
        ShowroomApiRuntime.class,
        ShowroomPersistentContentService.class,
        ShowroomPersistentNarrationService.class,
        ShowroomPersistentPreviewAssetService.class,
        ShowroomPersistentWorkflowService.class,
        ShowroomWorkflowFacade.class,
        ShowroomAssignmentService.class,
        ShowroomProductCommentService.class,
        NotifyMessageSendApiImpl.class,
        NotifySendServiceImpl.class,
        NotifyMessageServiceImpl.class,
        NotifyTemplateServiceImpl.class
})
class ShowroomHttpApiIntegrationTest extends BaseDbUnitTest {

    private static final String ASSIGNMENT_TEMPLATE_CODE = "SHOWROOM_ASSIGNMENT";

    @Resource
    private ShowroomAdminController adminController;

    @Resource
    private ShowroomPersistentContentService contentService;

    @Resource
    private ShowroomDisplayController displayController;

    @Resource
    private ShowroomPersistentPreviewAssetService previewAssetService;
    @Resource
    private ShowroomPersistentNarrationService narrationService;

    @MockBean
    private FileMapper fileMapper;

    @Resource
    private AdminUserMapper adminUserMapper;
    @Resource
    private DeptMapper deptMapper;
    @Resource
    private RoleMapper roleMapper;
    @Resource
    private UserRoleMapper userRoleMapper;
    @Resource
    private NotifyTemplateMapper notifyTemplateMapper;
    @Resource
    private NotifyMessageMapper notifyMessageMapper;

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
    void assignmentEndpointsShouldPersistNotifyLinkageAndAutoSubmit() {
        seedAssignmentActors(true);
        seedNotifyTemplate();
        var liveRevision = publishBaselineProduct();

        var assignment = adminController.createAssignment(new ShowroomAdminController.AssignmentCreateReqVO(
                "PRODUCT", liveRevision.productId(), "core_selling_points", 700L, 100L))
                .getCheckedData();
        assertNotNull(assignment.notifyMessageId());
        assertEquals("OPEN", assignment.status());
        assertNotNull(notifyMessageMapper.selectById(assignment.notifyMessageId()));

        var detail = adminController.getAssignment(assignment.assignmentId()).getCheckedData();
        assertEquals("旧卖点", detail.currentDraftValue());
        assertEquals(ASSIGNMENT_TEMPLATE_CODE, detail.notifyTemplateCode());

        var page = adminController.getAssignmentPage(new ShowroomAdminController.AssignmentPageReqVO(
                "PRODUCT", liveRevision.productId(), 700L, null, 1, 20)).getCheckedData();
        assertEquals(1, page.size());

        var result = adminController.completeAndSubmitAssignment(
                new ShowroomAdminController.AssignmentCompleteReqVO(
                        assignment.assignmentId(), "补充后的卖点", 700L, 300L)).getCheckedData();
        assertEquals("AUTO_SUBMITTED", result.assignment().status());
        assertEquals("PENDING_SUPERVISOR_REVIEW", result.changeRequest().status());
        assertEquals(assignment.assignmentId(), result.changeRequest().sourceAssignmentId());

        var updated = adminController.getAssignment(assignment.assignmentId()).getCheckedData();
        assertEquals("AUTO_SUBMITTED", updated.status());
        assertEquals("补充后的卖点", updated.currentDraftValue());
        assertNotNull(updated.lastChangeRequestId());
    }

    @Test
    void productCommentEndpointsShouldCreateReplyAndResolveThread() {
        var liveRevision = publishBaselineProduct();
        ShowroomChangeRequest request = adminController.submitProduct(new ShowroomAdminController.SubmitReqVO(
                liveRevision.productId(), liveRevision.revisionId(), List.of("target_market"),
                "product", 100L, 8L, 200L, 300L)).getCheckedData();

        var thread = adminController.createProductComment(new ShowroomAdminController.ProductCommentCreateReqVO(
                liveRevision.productId(), liveRevision.revisionId(), request.changeRequestId(),
                ShowroomCommentAnchorType.CHANGE_REQUEST.name(), null, 701L, "审批讨论")).getCheckedData();
        var reply = adminController.replyProductComment(new ShowroomAdminController.ProductCommentReplyReqVO(
                thread.commentId(), 702L, "已补充")).getCheckedData();
        var resolved = adminController.resolveProductComment(new ShowroomAdminController.ProductCommentResolveReqVO(
                thread.commentId(), 703L)).getCheckedData();

        assertEquals(thread.productId(), reply.productId());
        assertEquals(thread.changeRequestId(), reply.changeRequestId());
        assertEquals("RESOLVED", resolved.status());

        var page = adminController.getProductCommentPage(new ShowroomAdminController.ProductCommentPageReqVO(
                liveRevision.productId(), ShowroomCommentAnchorType.CHANGE_REQUEST.name(), null,
                request.changeRequestId(), "RESOLVED")).getCheckedData();
        assertEquals(2, page.size());
    }

    @Test
    void narrationGetAndDisplayPayloadShouldExposePersistedLiveAssets() {
        var liveRevision = publishBaselineProduct();
        FileDO previewFile = FileDO.builder()
                .id(99001L)
                .configId(28L)
                .name("preview.png")
                .path("showroom/preview/temp/20260519/preview.png")
                .url("http://127.0.0.1:9000/yudao/showroom/preview/temp/20260519/preview.png")
                .type("image/png")
                .size(123L)
                .build();
        when(fileMapper.selectById(99001L)).thenReturn(previewFile);
        FileDO narrationAudioFile = FileDO.builder()
                .id(99101L)
                .configId(29L)
                .name("product-audio.wav")
                .path("showroom/narration/test/product-audio.wav")
                .url("http://127.0.0.1:9000/yudao/showroom/narration/test/product-audio.wav")
                .type("audio/wav")
                .size(456L)
                .build();
        when(fileMapper.selectById(99101L)).thenReturn(narrationAudioFile);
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
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/temp/20260519/preview.png",
                displayProduct.productCard().previewImageUrl());
        assertFalse(displayProduct.productCard().previewImageUrl().contains("/infra/file/get?id="));

        var displayHall = displayController.getHall(hall.hallId()).getCheckedData();
        assertEquals("/admin-api/infra/file/28/get/showroom/preview/temp/20260519/preview.png",
                displayHall.productCards().get(0).previewImageUrl());
        assertFalse(displayHall.productCards().get(0).previewImageUrl().contains("/infra/file/get?id="));
    }

    @Test
    void displayProductShouldFallbackToCoverImageWhenPreviewAssetIsAbsent() {
        var liveRevision = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "YT-COVER-001", "封面导管", "Cover Catheter",
                        Map.of("target_market", "市场一",
                                "cover_image", "https://cdn.example.com/showroom/product-cover.png")))
                .revisionId(), 901L);

        var displayProduct = displayController.getProduct(liveRevision.productId()).getCheckedData();

        assertEquals("https://cdn.example.com/showroom/product-cover.png",
                displayProduct.productCard().previewImageUrl());
    }

    @Test
    void productPageShouldExposeLatestZhNarrationAudioAndVoiceWithoutFallback() {
        var withAudioRevision = publishBaselineProduct();
        ShowroomNarrationKey zhKeyWithAudio = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT,
                withAudioRevision.productId(), ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);
        ShowroomNarrationKey enKeyWithAudio = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT,
                withAudioRevision.productId(), ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.EN);

        ShowroomNarrationVersion zhWithAudio = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                zhKeyWithAudio.targetType(), zhKeyWithAudio.targetId(), withAudioRevision.revisionId(),
                zhKeyWithAudio.audienceType(), zhKeyWithAudio.language(), "中文讲解", true));
        zhWithAudio = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(
                zhWithAudio.id(), 99101L, 65, "ruoxi"));
        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(zhWithAudio.id()).id(), 200L).id(), 300L).id());

        ShowroomNarrationVersion enWithAudio = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                enKeyWithAudio.targetType(), enKeyWithAudio.targetId(), withAudioRevision.revisionId(),
                enKeyWithAudio.audienceType(), enKeyWithAudio.language(), "English narration", true));
        enWithAudio = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(
                enWithAudio.id(), 99102L, 66, "xiaoyun"));
        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(enWithAudio.id()).id(), 201L).id(), 301L).id());

        var noAudioLatestRevision = contentService.publishProductRevision(contentService.saveProductDraft(
                new ShowroomProductDraft(null, "YT-GW-002", "导管鞘组 V2", "Introducer Sheath Set II",
                        Map.of("target_market", "市场二", "registration_certificate", "注册证 V2",
                                "core_selling_points", "卖点二")))
                .revisionId(), 902L);
        ShowroomNarrationKey zhKeyNoAudio = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT,
                noAudioLatestRevision.productId(), ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);

        ShowroomNarrationVersion zhPublishedOld = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                zhKeyNoAudio.targetType(), zhKeyNoAudio.targetId(), noAudioLatestRevision.revisionId(),
                zhKeyNoAudio.audienceType(), zhKeyNoAudio.language(), "旧中文讲解", false));
        zhPublishedOld = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(
                zhPublishedOld.id(), 99201L, 67, "ruoxi"));
        narrationService.publish(narrationService.gaoxinApprove(
                narrationService.supervisorApprove(narrationService.submit(zhPublishedOld.id()).id(), 202L).id(), 302L).id());

        ShowroomNarrationVersion zhLatestWithoutAudio = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                zhKeyNoAudio.targetType(), zhKeyNoAudio.targetId(), noAudioLatestRevision.revisionId(),
                zhKeyNoAudio.audienceType(), zhKeyNoAudio.language(), "新中文讲解无音频", false));

        var page = adminController.getProductPage(new ShowroomAdminController.PageQueryReqVO(null, 1, 20))
                .getCheckedData();
        var withAudioRow = page.stream().filter(row -> row.productId().equals(withAudioRevision.productId())).findFirst().orElseThrow();
        var noAudioRow = page.stream().filter(row -> row.productId().equals(noAudioLatestRevision.productId())).findFirst().orElseThrow();

        assertNotNull(withAudioRow.latestNarration());
        assertEquals(zhWithAudio.id(), withAudioRow.latestNarration().narrationVersionId());
        assertEquals("ZH", withAudioRow.latestNarration().language());
        assertEquals("PUBLIC", withAudioRow.latestNarration().audienceType());
        assertTrue(withAudioRow.latestNarration().audioReady());
        assertEquals("/admin-api/infra/file/29/get/showroom/narration/test/product-audio.wav",
                withAudioRow.latestNarration().audioUrl());
        assertEquals("ruoxi", withAudioRow.latestNarration().voice());

        assertNotNull(noAudioRow.latestNarration());
        assertEquals(zhLatestWithoutAudio.id(), noAudioRow.latestNarration().narrationVersionId());
        assertFalse(noAudioRow.latestNarration().audioReady());
        assertEquals("", noAudioRow.latestNarration().audioUrl());
        assertEquals("", noAudioRow.latestNarration().voice());
    }

    private ShowroomProductRevision publishBaselineProduct() {
        var baseline = contentService.saveProductDraft(new ShowroomProductDraft(
                null, "YT-GW-001", "导管鞘组 V1", "Introducer Sheath Set",
                Map.of("target_market", "旧市场", "registration_certificate", "注册证 V1",
                        "core_selling_points", "旧卖点")));
        return contentService.publishProductRevision(baseline.revisionId(), 901L);
    }

    private void seedNotifyTemplate() {
        NotifyTemplateDO template = NotifyTemplateDO.builder()
                .name("展厅指派提醒")
                .code(ASSIGNMENT_TEMPLATE_CODE)
                .nickname("展厅系统")
                .content("请处理{fieldCode}")
                .params(List.of("fieldCode"))
                .type(1)
                .status(ENABLE.getStatus())
                .remark("assignment notify")
                .build();
        notifyTemplateMapper.insert(template);
    }

    private void seedAssignmentActors(boolean assignEditorRole) {
        deptMapper.deleteById(10L);
        adminUserMapper.deleteById(200L);
        adminUserMapper.deleteById(700L);
        roleMapper.deleteById(30L);
        userRoleMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserRoleDO>()
                .eq(UserRoleDO::getUserId, 700L));

        var leader = new cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO();
        leader.setId(200L);
        leader.setUsername("leader");
        leader.setPassword("pwd");
        leader.setNickname("部门负责人");
        leader.setDeptId(10L);
        leader.setStatus(ENABLE.getStatus());
        leader.setCreateTime(LocalDateTime.now());
        adminUserMapper.insert(leader);

        var assignee = new cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO();
        assignee.setId(700L);
        assignee.setUsername("editor");
        assignee.setPassword("pwd");
        assignee.setNickname("编辑");
        assignee.setDeptId(10L);
        assignee.setStatus(ENABLE.getStatus());
        assignee.setCreateTime(LocalDateTime.now());
        adminUserMapper.insert(assignee);

        var dept = new cn.iocoder.yudao.module.system.dal.dataobject.dept.DeptDO();
        dept.setId(10L);
        dept.setName("展厅部");
        dept.setParentId(0L);
        dept.setSort(1);
        dept.setLeaderUserId(200L);
        dept.setStatus(ENABLE.getStatus());
        dept.setCreateTime(LocalDateTime.now());
        deptMapper.insert(dept);

        var role = new cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO();
        role.setId(30L);
        role.setName("编辑角色");
        role.setCode("EDITOR");
        role.setSort(1);
        role.setStatus(ENABLE.getStatus());
        role.setType(2);
        role.setDataScope(1);
        role.setCreateTime(LocalDateTime.now());
        roleMapper.insert(role);

        if (assignEditorRole) {
            UserRoleDO userRole = new UserRoleDO();
            userRole.setUserId(700L);
            userRole.setRoleId(30L);
            userRoleMapper.insert(userRole);
        }
    }
}
