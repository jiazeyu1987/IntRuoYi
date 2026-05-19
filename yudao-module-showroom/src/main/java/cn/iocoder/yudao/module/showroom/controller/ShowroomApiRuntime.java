package cn.iocoder.yudao.module.showroom.controller;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomCommentAnchorType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyRevision;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanySnapshot;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHall;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallProductMapping;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductComment;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductSnapshot;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomContentOperations;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import cn.iocoder.yudao.module.showroom.foundation.enums.ShowroomFieldTierEnum;
import cn.iocoder.yudao.module.showroom.foundation.meta.ShowroomFieldCatalog;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudienceType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudioDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationKey;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationOperations;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationTargetType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequestItem;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomVersionAudit;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomWorkflowStart;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ShowroomApiRuntime {

    private static final ShowroomApiRuntime SHARED = new ShowroomApiRuntime();

    private final ShowroomContentOperations contentService;
    private final ShowroomWorkflowService workflowService;
    private final ShowroomProductCommentService commentService;
    private final ShowroomNarrationOperations narrationService;
    private final Map<Long, ShowroomChangeRequest> changeRequests = new LinkedHashMap<>();

    public ShowroomApiRuntime() {
        this(new ShowroomContentService());
    }

    @Autowired
    public ShowroomApiRuntime(ShowroomPersistentContentService contentService,
                              ShowroomPersistentNarrationService narrationService) {
        this(contentService, new ShowroomWorkflowService(), new ShowroomProductCommentService(), narrationService);
    }

    private ShowroomApiRuntime(ShowroomContentOperations contentService) {
        this(contentService, new ShowroomWorkflowService(), new ShowroomProductCommentService(),
                ShowroomNarrationService.withoutAudioAdapter(Clock.systemUTC()));
    }

    ShowroomApiRuntime(ShowroomContentOperations contentService, ShowroomWorkflowService workflowService,
                       ShowroomProductCommentService commentService, ShowroomNarrationOperations narrationService) {
        this.contentService = contentService;
        this.workflowService = workflowService;
        this.commentService = commentService;
        this.narrationService = narrationService;
    }

    public static ShowroomApiRuntime shared() {
        return SHARED;
    }

    public ShowroomCompanyRevision saveCompanyDraft(ShowroomAdminController.CompanyDraftReqVO req) {
        return contentService.saveCompanyDraft(new ShowroomCompanyDraft(req.companyId(), req.companyType(),
                req.displayName(), requireMap(req.fields(), "SHOWROOM_REQUIRED_FIELD_MISSING: company fields are required")));
    }

    public ShowroomAdminController.CompanyCurrentRespVO getCompanyCurrent() {
        ShowroomCompanyRevision revision = contentService.findCurrentOrLatestCompanyRevision()
                .orElse(new ShowroomCompanyRevision(0L, null, 0, "DRAFT", Map.of()));
        return new ShowroomAdminController.CompanyCurrentRespVO(revision.companyId(), revision.revisionId(),
                revision.revisionNo(), revision.status(), revision.fields());
    }

    public ShowroomProductRevision saveProductDraft(ShowroomAdminController.ProductDraftReqVO req) {
        return contentService.saveProductDraft(new ShowroomProductDraft(req.productId(), req.productCode(),
                req.nameCn(), req.nameEn(), requireMap(req.fields(),
                "SHOWROOM_REQUIRED_FIELD_MISSING: product fields are required")));
    }

    public List<ShowroomProductSnapshot> listProducts() {
        return contentService.listProducts();
    }

    public List<ShowroomProductSnapshot> listProducts(ShowroomAdminController.PageQueryReqVO req) {
        return contentService.listProducts(req.keyword(), req.pageNo(), req.pageSize());
    }

    public void deleteProduct(Long productId) {
        contentService.deleteProduct(productId);
    }

    public ShowroomProductRevision getProductRevision(Long productId) {
        return contentService.getCurrentOrLatestProductRevision(productId);
    }

    public ShowroomHall createHall(ShowroomAdminController.HallSaveReqVO req) {
        return contentService.createHall(req.hallCode(), req.name(), req.description());
    }

    public ShowroomHall updateHall(ShowroomAdminController.HallUpdateReqVO req) {
        return contentService.updateHall(req.hallId(), req.name(), req.description());
    }

    public ShowroomHall updateHallProductMapping(ShowroomAdminController.HallMappingReqVO req) {
        List<ShowroomHallProductMapping> mappings = requireList(req.products(),
                "SHOWROOM_REQUIRED_FIELD_MISSING: hall product mappings are required")
                .stream()
                .map(item -> new ShowroomHallProductMapping(item.productId(), item.displayOrder()))
                .toList();
        return contentService.replaceHallProductMappings(req.hallId(), mappings);
    }

    public List<ShowroomHall> listHalls() {
        return contentService.listHalls();
    }

    public List<ShowroomHall> listHalls(ShowroomAdminController.PageQueryReqVO req) {
        return contentService.listHalls(req.keyword(), req.pageNo(), req.pageSize());
    }

    public void deleteHall(Long hallId) {
        contentService.deleteHall(hallId);
    }

    public ShowroomChangeRequest submit(String targetType, ShowroomAdminController.SubmitReqVO req) {
        List<ShowroomChangeRequestItem> items = new ArrayList<>();
        Map<String, String> fields = revisionFields(targetType, req.targetRevisionId());
        for (String fieldCode : requireList(req.fieldCodes(), "SHOWROOM_REQUIRED_FIELD_MISSING: field codes are required")) {
            items.add(new ShowroomChangeRequestItem(fieldCode, null, fields.get(fieldCode)));
        }
        ShowroomChangeRequest changeRequest = workflowService.submit(new ShowroomWorkflowStart(targetType,
                req.targetId(), req.targetRevisionId(), req.moduleCode(), "SHOWROOM_ADMIN", req.submittedBy(),
                req.submitterDeptId(), req.supervisorUserId(), req.gaoxinUserId(), null, items));
        changeRequests.put(changeRequest.changeRequestId(), changeRequest);
        return changeRequest;
    }

    public ShowroomChangeRequest supervisorApprove(ShowroomAdminController.ApprovalActionReqVO req) {
        ShowroomChangeRequest approved = workflowService.supervisorApprove(req.id(), req.reviewerUserId());
        changeRequests.put(approved.changeRequestId(), approved);
        return approved;
    }

    public ShowroomChangeRequest gaoxinApproveAndPublish(ShowroomAdminController.ApprovalActionReqVO req) {
        ShowroomChangeRequest approved = workflowService.gaoxinApprove(req.id(), req.reviewerUserId());
        if ("COMPANY".equals(approved.targetType())) {
            contentService.publishCompanyRevision(approved.targetRevisionId(), req.reviewerUserId());
        } else if ("PRODUCT".equals(approved.targetType())) {
            contentService.publishProductRevision(approved.targetRevisionId(), req.reviewerUserId());
        }
        ShowroomChangeRequest published = workflowService.markPublished(approved.changeRequestId(), req.reviewerUserId());
        changeRequests.put(published.changeRequestId(), published);
        return published;
    }

    public List<ShowroomChangeRequest> listChangeRequests() {
        return List.copyOf(changeRequests.values());
    }

    public ShowroomChangeRequest getChangeRequest(Long id) {
        ShowroomChangeRequest changeRequest = changeRequests.get(id);
        if (changeRequest == null) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: change request not found");
        }
        return changeRequest;
    }

    public List<ShowroomVersionAudit> versionAudits(String targetType, Long targetId) {
        return contentService.versionAudits(targetType, targetId);
    }

    public ShowroomProductComment createComment(ShowroomAdminController.ProductCommentCreateReqVO req) {
        return commentService.createThread(req.productId(), req.targetRevisionId(), req.changeRequestId(),
                ShowroomCommentAnchorType.valueOf(req.anchorType()), req.anchorKey(), req.createdBy(), req.content());
    }

    public List<ShowroomProductComment> pageComments(ShowroomAdminController.ProductCommentPageReqVO req) {
        ShowroomCommentAnchorType anchorType = req.anchorType() == null ? null
                : ShowroomCommentAnchorType.valueOf(req.anchorType());
        return commentService.pageByProduct(req.productId(), anchorType, req.anchorKey(), req.changeRequestId());
    }

    public ShowroomNarrationVersion saveNarrationDraft(ShowroomAdminController.NarrationDraftReqVO req) {
        ShowroomNarrationVersion version = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.valueOf(req.targetType()), req.targetId(), req.sourceRevisionId(),
                ShowroomNarrationAudienceType.valueOf(req.audienceType()),
                ShowroomNarrationLanguage.valueOf(req.language()), req.scriptText(), req.generatedByAi()));
        if (req.audioFileId() != null) {
            if (req.audioDurationSeconds() == null || req.audioDurationSeconds() <= 0) {
                throw new IllegalStateException("SHOWROOM_AUDIO_GENERATION_FAILED: audio duration is required");
            }
            version = narrationService.attachAudio(new ShowroomNarrationAudioDraftCommand(version.id(),
                    req.audioFileId(), req.audioDurationSeconds()));
        }
        return version;
    }

    public ShowroomNarrationVersion generateNarrationAudio(ShowroomAdminController.NarrationAudioGenerateReqVO req) {
        return narrationService.generateAudio(req.narrationVersionId());
    }

    public ShowroomNarrationVersion submitNarration(ShowroomAdminController.NarrationSubmitReqVO req) {
        narrationService.submit(req.narrationVersionId());
        narrationService.supervisorApprove(req.narrationVersionId(), req.supervisorUserId());
        narrationService.gaoxinApprove(req.narrationVersionId(), req.gaoxinUserId());
        return narrationService.publish(req.narrationVersionId());
    }

    public ShowroomDisplayController.HomePayload displayHome() {
        ShowroomCompanyRevision company = contentService.requireCurrentCompanyRevision();
        List<ShowroomDisplayController.DisplayCard> hallEntries = contentService.listHalls().stream()
                .map(hall -> new ShowroomDisplayController.DisplayCard(hall.hallId(), hall.name(),
                        hall.hallCode(), false, ""))
                .toList();
        return new ShowroomDisplayController.HomePayload(companySummary(company), hallEntries,
                narrationSummary("COMPANY", company.companyId()));
    }

    public ShowroomDisplayController.CompanyPayload displayCompany() {
        ShowroomCompanyRevision company = contentService.requireCurrentCompanyRevision();
        ShowroomCompanySnapshot snapshot = contentService.getCompany(company.companyId());
        return new ShowroomDisplayController.CompanyPayload(snapshot.displayName(), company.fields().getOrDefault(
                "development_history", ""), companyFields(company.fields()), narrationSummary("COMPANY",
                company.companyId()));
    }

    public ShowroomDisplayController.HallPayload displayHall(Long hallId) {
        ShowroomHall hall = contentService.getHall(hallId);
        List<ShowroomDisplayController.DisplayCard> productCards = hall.productMappings().stream()
                .map(mapping -> productCard(mapping.productId()))
                .toList();
        return new ShowroomDisplayController.HallPayload(new ShowroomDisplayController.HallInfo(hall.hallId(),
                hall.name(), hall.description()), productCards, List.of(), narrationSummary("HALL", hall.hallId()));
    }

    public ShowroomDisplayController.ProductPayload displayProduct(Long productId) {
        ShowroomProductRevision revision = contentService.requireCurrentProductRevision(productId);
        return new ShowroomDisplayController.ProductPayload(productCard(productId), productFields(revision),
                narrationSummary("PRODUCT", productId));
    }

    public ShowroomDisplayController.NarrationPayload displayNarration(String targetType, Long targetId,
                                                                       String audienceType, String language) {
        ShowroomNarrationVersion version = narrationService.live(new ShowroomNarrationKey(
                ShowroomNarrationTargetType.valueOf(targetType), targetId,
                ShowroomNarrationAudienceType.valueOf(audienceType), ShowroomNarrationLanguage.valueOf(language)))
                .orElseThrow(() -> new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: live narration not found"));
        return new ShowroomDisplayController.NarrationPayload(version.scriptText(),
                "/infra/file/get?id=" + version.audioFileId());
    }

    private ShowroomDisplayController.CompanySummary companySummary(ShowroomCompanyRevision company) {
        ShowroomCompanySnapshot snapshot = contentService.getCompany(company.companyId());
        return new ShowroomDisplayController.CompanySummary(company.companyId(), snapshot.displayName(),
                company.fields().getOrDefault("development_history", ""));
    }

    private ShowroomDisplayController.DisplayCard productCard(Long productId) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        if (!snapshot.live()) {
            return new ShowroomDisplayController.DisplayCard(productId, snapshot.productCode(), "", true, "");
        }
        ShowroomProductRevision revision = contentService.requireCurrentProductRevision(productId);
        return new ShowroomDisplayController.DisplayCard(productId, revision.nameCn(), revision.nameEn(),
                revision.incomplete(), "");
    }

    private List<ShowroomDisplayController.PublicField> companyFields(Map<String, String> fields) {
        return fields.entrySet().stream()
                .map(entry -> new ShowroomDisplayController.PublicField(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<ShowroomDisplayController.PublicField> productFields(ShowroomProductRevision revision) {
        List<ShowroomDisplayController.PublicField> fields = new ArrayList<>();
        fields.add(new ShowroomDisplayController.PublicField("中文名称", revision.nameCn()));
        fields.add(new ShowroomDisplayController.PublicField("英文名称", revision.nameEn()));
        revision.fields().forEach((fieldCode, value) -> {
            if (ShowroomFieldCatalog.productField(fieldCode).tier() == ShowroomFieldTierEnum.BASIC) {
                fields.add(new ShowroomDisplayController.PublicField(fieldCode, value));
            }
        });
        return List.copyOf(fields);
    }

    private ShowroomDisplayController.NarrationSummary narrationSummary(String targetType, Long targetId) {
        return new ShowroomDisplayController.NarrationSummary(targetType, targetId);
    }

    private Map<String, String> revisionFields(String targetType, Long revisionId) {
        if ("COMPANY".equals(targetType)) {
            return contentService.getCompanyRevision(revisionId).fields();
        }
        if ("PRODUCT".equals(targetType)) {
            ShowroomProductRevision revision = contentService.getProductRevision(revisionId);
            Map<String, String> fields = new LinkedHashMap<>(revision.fields());
            fields.put("name_cn", revision.nameCn());
            fields.put("name_en", revision.nameEn());
            return fields;
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unsupported target type " + targetType);
    }

    private static Map<String, String> requireMap(Map<String, String> value, String message) {
        if (value == null) {
            throw new IllegalStateException(message);
        }
        return Map.copyOf(value);
    }

    private static <T> List<T> requireList(List<T> value, String message) {
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(message);
        }
        return List.copyOf(value);
    }

}
