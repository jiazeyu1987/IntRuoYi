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
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetKey;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetOperations;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetService;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPreviewAssetTargetType;
import cn.iocoder.yudao.module.showroom.asset.ShowroomPersistentPreviewAssetService;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Component
public class ShowroomApiRuntime {

    private static final ShowroomApiRuntime SHARED = new ShowroomApiRuntime();
    private static final List<ShowroomNarrationLanguage> ADMIN_NARRATION_LANGUAGES = List.of(
            ShowroomNarrationLanguage.ZH, ShowroomNarrationLanguage.EN);
    private static final ShowroomNarrationAudienceType ADMIN_NARRATION_AUDIENCE = ShowroomNarrationAudienceType.PUBLIC;
    private static final Map<String, String> COMPANY_FIELD_LABELS = Map.ofEntries(
            Map.entry("development_history", "发展历程"),
            Map.entry("park_introduction", "园区介绍"),
            Map.entry("incubation_platform", "孵化平台"),
            Map.entry("subsidiary_overview", "子公司概览"),
            Map.entry("stock_info", "股票信息"),
            Map.entry("core_manufacturing_capability", "核心制造能力"),
            Map.entry("honors_awards", "荣誉奖项")
    );
    private static final Map<String, String> PRODUCT_FIELD_LABELS = Map.ofEntries(
            Map.entry("name_cn", "中文名称"),
            Map.entry("name_en", "英文名称"),
            Map.entry("owner_company_id", "所属公司"),
            Map.entry("product_owner_type", "产品归属"),
            Map.entry("lifecycle_stage", "生命周期"),
            Map.entry("target_market", "目标市场"),
            Map.entry("pipeline_layout", "管线布局"),
            Map.entry("indication_content", "适应症内容"),
            Map.entry("core_selling_points", "核心卖点"),
            Map.entry("model_specification", "型号规格"),
            Map.entry("registration_certificate", "注册证"),
            Map.entry("clinical_effect", "临床效果"),
            Map.entry("fim_status", "FIM状态")
    );

    private final ShowroomContentOperations contentService;
    private final ShowroomWorkflowService workflowService;
    private final ShowroomProductCommentService commentService;
    private final ShowroomNarrationOperations narrationService;
    private final ShowroomPreviewAssetOperations previewAssetService;
    private final Map<Long, ShowroomChangeRequest> changeRequests = new LinkedHashMap<>();

    public ShowroomApiRuntime() {
        this(new ShowroomContentService());
    }

    @Autowired
    public ShowroomApiRuntime(ShowroomPersistentContentService contentService,
                              ShowroomPersistentNarrationService narrationService,
                              ShowroomPersistentPreviewAssetService previewAssetService) {
        this(contentService, new ShowroomWorkflowService(), new ShowroomProductCommentService(), narrationService,
                previewAssetService);
    }

    private ShowroomApiRuntime(ShowroomContentOperations contentService) {
        this(contentService, new ShowroomWorkflowService(), new ShowroomProductCommentService(),
                ShowroomNarrationService.withoutAudioAdapter(Clock.systemUTC()),
                new ShowroomPreviewAssetService(Clock.systemUTC()));
    }

    ShowroomApiRuntime(ShowroomContentOperations contentService, ShowroomWorkflowService workflowService,
                       ShowroomProductCommentService commentService, ShowroomNarrationOperations narrationService,
                       ShowroomPreviewAssetOperations previewAssetService) {
        this.contentService = contentService;
        this.workflowService = workflowService;
        this.commentService = commentService;
        this.narrationService = narrationService;
        this.previewAssetService = previewAssetService;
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
        if (revision.companyId() == null || revision.companyId() == 0L) {
            return new ShowroomAdminController.CompanyCurrentRespVO(0L, null, 0, "DRAFT", Map.of(),
                    "", "", false);
        }
        ShowroomCompanySnapshot snapshot = contentService.getCompany(revision.companyId());
        return new ShowroomAdminController.CompanyCurrentRespVO(revision.companyId(), revision.revisionId(),
                revision.revisionNo(), revision.status(), revision.fields(), snapshot.companyType(),
                snapshot.displayName(), snapshot.live());
    }

    public ShowroomProductRevision saveProductDraft(ShowroomAdminController.ProductDraftReqVO req) {
        return contentService.saveProductDraft(new ShowroomProductDraft(req.productId(), req.productCode(),
                req.nameCn(), req.nameEn(), requireMap(req.fields(),
                "SHOWROOM_REQUIRED_FIELD_MISSING: product fields are required")));
    }

    public List<ShowroomProductSnapshot> listProducts() {
        return contentService.listProducts();
    }

    public List<ShowroomAdminController.ProductPageRespVO> listProducts(ShowroomAdminController.PageQueryReqVO req) {
        return page(contentService.listProducts().stream()
                .map(this::toProductPage)
                .filter(row -> matchesProductKeyword(row, req.keyword()))
                .filter(row -> matchesStringFilter(req.ownerCompanyId(), row.revision().fields().get("owner_company_id")))
                .filter(row -> matchesStringFilter(req.ownerType(), row.revision().fields().get("product_owner_type")))
                .filter(row -> matchesStringFilter(req.lifecycleStage(), row.revision().fields().get("lifecycle_stage")))
                .filter(row -> matchesIncompleteFilter(req.incompleteStatus(), row.incomplete()))
                .filter(row -> matchesApprovalStatus(req.approvalStatus(), row.revision().status()))
                .toList(), req.pageNo(), req.pageSize());
    }

    public void deleteProduct(Long productId) {
        contentService.deleteProduct(productId);
    }

    public ShowroomProductRevision getProductRevision(Long productId) {
        return contentService.getCurrentOrLatestProductRevision(productId);
    }

    public ShowroomAdminController.ProductDetailRespVO getProductDetail(Long productId) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        ShowroomProductRevision revision = contentService.getCurrentOrLatestProductRevision(productId);
        return toProductDetail(snapshot, revision);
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

    public List<ShowroomAdminController.HallPageRespVO> listHalls(ShowroomAdminController.PageQueryReqVO req) {
        return page(contentService.listHalls().stream()
                .filter(hall -> matchesHallKeyword(hall, req.keyword()))
                .map(this::toHallPage)
                .toList(), req.pageNo(), req.pageSize());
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

    public List<ShowroomAdminController.VersionHistoryRespVO> versionHistory(String targetType, Long targetId) {
        Map<Long, List<ShowroomVersionAudit>> auditsByRevisionId = new LinkedHashMap<>();
        for (ShowroomVersionAudit audit : contentService.versionAudits(targetType, targetId)) {
            if (audit.revisionId() == null) {
                continue;
            }
            auditsByRevisionId.computeIfAbsent(audit.revisionId(), ignored -> new ArrayList<>()).add(audit);
        }
        return auditsByRevisionId.entrySet().stream()
                .map(entry -> toVersionHistory(targetType, entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing((ShowroomAdminController.VersionHistoryRespVO item) ->
                        Optional.ofNullable(item.revisionNo()).orElse(0)).reversed())
                .toList();
    }

    public ShowroomNarrationVersion getNarration(String targetType, Long targetId, String audienceType,
                                                 String language) {
        return narrationService.latest(new ShowroomNarrationKey(ShowroomNarrationTargetType.valueOf(targetType),
                targetId, ShowroomNarrationAudienceType.valueOf(audienceType),
                ShowroomNarrationLanguage.valueOf(language)))
                .orElseThrow(() -> new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: narration not found"));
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
                        hall.hallCode(), false, previewImageUrl(ShowroomPreviewAssetTargetType.HALL, hall.hallId())))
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
            return new ShowroomDisplayController.DisplayCard(productId, snapshot.productCode(), "", true,
                    previewImageUrl(ShowroomPreviewAssetTargetType.PRODUCT, productId));
        }
        ShowroomProductRevision revision = contentService.requireCurrentProductRevision(productId);
        return new ShowroomDisplayController.DisplayCard(productId, revision.nameCn(), revision.nameEn(),
                revision.incomplete(), previewImageUrl(ShowroomPreviewAssetTargetType.PRODUCT, productId));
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

    private String previewImageUrl(ShowroomPreviewAssetTargetType targetType, Long targetId) {
        return previewAssetService.liveImageFileId(new ShowroomPreviewAssetKey(targetType, targetId))
                .map(fileId -> "/infra/file/get?id=" + fileId)
                .orElse("");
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

    private ShowroomAdminController.ProductPageRespVO toProductPage(ShowroomProductSnapshot snapshot) {
        ShowroomProductRevision revision = contentService.getCurrentOrLatestProductRevision(snapshot.productId());
        ShowroomAdminController.ProductDetailRespVO detail = toProductDetail(snapshot, revision);
        return new ShowroomAdminController.ProductPageRespVO(snapshot.productId(), snapshot.productCode(),
                snapshot.currentRevisionId().orElse(null), snapshot.incomplete(), snapshot.live(), detail);
    }

    private ShowroomAdminController.ProductDetailRespVO toProductDetail(ShowroomProductSnapshot snapshot,
                                                                        ShowroomProductRevision revision) {
        return new ShowroomAdminController.ProductDetailRespVO(snapshot.productId(), snapshot.productCode(),
                snapshot.currentRevisionId().orElse(null), snapshot.incomplete(), snapshot.live(),
                revision.revisionId(), revision.revisionNo(), revision.status(), revision.nameCn(), revision.nameEn(),
                Map.copyOf(revision.fields()), List.of(), discussionSummary(snapshot.productId()),
                narrationAvailability(snapshot.productId()));
    }

    private ShowroomAdminController.DiscussionSummaryRespVO discussionSummary(Long productId) {
        List<ShowroomProductComment> comments = commentService.pageByProduct(productId, null, null, null);
        int resolved = (int) comments.stream()
                .filter(comment -> Objects.equals("RESOLVED", comment.status()))
                .count();
        return new ShowroomAdminController.DiscussionSummaryRespVO(comments.size(),
                comments.size() - resolved, resolved);
    }

    private List<ShowroomAdminController.NarrationAvailabilityRespVO> narrationAvailability(Long productId) {
        return ADMIN_NARRATION_LANGUAGES.stream()
                .map(language -> narrationService.live(new ShowroomNarrationKey(
                        ShowroomNarrationTargetType.PRODUCT, productId, ADMIN_NARRATION_AUDIENCE, language))
                        .map(version -> new ShowroomAdminController.NarrationAvailabilityRespVO(version.id(),
                                version.key().language().name(), version.key().audienceType().name(),
                                version.status().name(), version.live(), version.audioFileId() != null))
                        .orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    private ShowroomAdminController.HallPageRespVO toHallPage(ShowroomHall hall) {
        List<ShowroomAdminController.HallProductMappingReqVO> mappings = hall.productMappings().stream()
                .map(mapping -> new ShowroomAdminController.HallProductMappingReqVO(mapping.productId(),
                        mapping.displayOrder()))
                .toList();
        return new ShowroomAdminController.HallPageRespVO(hall.hallId(), hall.hallCode(), hall.name(),
                hall.description(), mappings, mappings.size());
    }

    private ShowroomAdminController.VersionHistoryRespVO toVersionHistory(String targetType, Long revisionId,
                                                                          List<ShowroomVersionAudit> audits) {
        Integer revisionNo = null;
        String status = null;
        if ("COMPANY".equals(targetType)) {
            ShowroomCompanyRevision revision = contentService.getCompanyRevision(revisionId);
            revisionNo = revision.revisionNo();
            status = revision.status();
        } else if ("PRODUCT".equals(targetType)) {
            ShowroomProductRevision revision = contentService.getProductRevision(revisionId);
            revisionNo = revision.revisionNo();
            status = revision.status();
        }
        List<ShowroomAdminController.VersionDiffItemRespVO> diffItems = audits.stream()
                .map(audit -> new ShowroomAdminController.VersionDiffItemRespVO(audit.fieldCode(),
                        fieldLabel(targetType, audit.fieldCode()), audit.oldValueJson(), audit.newValueJson(),
                        audit.operatorId(), audit.operatorAction(), audit.createdAt()))
                .toList();
        return new ShowroomAdminController.VersionHistoryRespVO(revisionId, revisionNo, status, diffItems);
    }

    private static boolean matchesProductKeyword(ShowroomAdminController.ProductPageRespVO row, String keyword) {
        if (!hasText(keyword)) {
            return true;
        }
        return containsIgnoreCase(row.productCode(), keyword)
                || containsIgnoreCase(row.revision().nameCn(), keyword)
                || containsIgnoreCase(row.revision().nameEn(), keyword);
    }

    private static boolean matchesHallKeyword(ShowroomHall hall, String keyword) {
        if (!hasText(keyword)) {
            return true;
        }
        return containsIgnoreCase(hall.hallCode(), keyword)
                || containsIgnoreCase(hall.name(), keyword)
                || containsIgnoreCase(hall.description(), keyword);
    }

    private static boolean matchesStringFilter(String expected, String actual) {
        return !hasText(expected) || Objects.equals(expected, actual);
    }

    private static boolean matchesIncompleteFilter(String expected, boolean incomplete) {
        if (!hasText(expected)) {
            return true;
        }
        return ("INCOMPLETE".equals(expected) && incomplete)
                || ("COMPLETE".equals(expected) && !incomplete);
    }

    private static boolean matchesApprovalStatus(String expected, String actual) {
        return !hasText(expected) || Objects.equals(expected, actual);
    }

    private static <T> List<T> page(List<T> values, Integer pageNo, Integer pageSize) {
        int resolvedPageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int resolvedPageSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 20);
        int fromIndex = Math.min((resolvedPageNo - 1) * resolvedPageSize, values.size());
        int toIndex = Math.min(fromIndex + resolvedPageSize, values.size());
        return values.subList(fromIndex, toIndex);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static boolean containsIgnoreCase(String value, String keyword) {
        return value != null && keyword != null && value.toLowerCase().contains(keyword.toLowerCase());
    }

    private static String fieldLabel(String targetType, String fieldCode) {
        if ("COMPANY".equals(targetType)) {
            return COMPANY_FIELD_LABELS.getOrDefault(fieldCode, fieldCode);
        }
        if ("PRODUCT".equals(targetType)) {
            return PRODUCT_FIELD_LABELS.getOrDefault(fieldCode, fieldCode);
        }
        return fieldCode;
    }

}
