package cn.iocoder.yudao.module.showroom.controller;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.ai.service.tts.AiTtsAliyunNlsCredentialService;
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
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.cover.ShowroomProductCoverImageService;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.admin.vo.product.ShowroomProductExcelVO;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.showroom.dal.dataobject.asset.ShowroomPreviewAssetVersionDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.workflow.ShowroomChangeRequestDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.asset.ShowroomPreviewAssetVersionMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionRelationMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.workflow.ShowroomChangeRequestMapper;
import cn.iocoder.yudao.module.showroom.foundation.enums.ShowroomFieldTierEnum;
import cn.iocoder.yudao.module.showroom.foundation.meta.ShowroomFieldDisplaySupport;
import cn.iocoder.yudao.module.showroom.foundation.meta.ShowroomFieldCatalog;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudienceType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationAudioDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationCodexService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomCompanyNarrationTranslationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationDraftCommand;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationKey;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationLanguage;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationOperations;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationTargetType;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.narration.ShowroomPersistentNarrationService;
import cn.iocoder.yudao.module.showroom.narration.ShowroomProductNarrationCodexService;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomVersionAudit;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentDetail;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ShowroomApiRuntime {

    private static final String TARGET_COMPANY = "COMPANY";
    private static final String TARGET_PRODUCT = "PRODUCT";
    private static final String TARGET_HALL = "HALL";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_PUBLISHED = "PUBLISHED";
    private static final String STATUS_IN_FILLING = "IN_FILLING";
    private static final String STATUS_PENDING_SUPERVISOR_REVIEW = "PENDING_SUPERVISOR_REVIEW";
    private static final String STATUS_PENDING_SUPERVISOR_APPROVAL = "PENDING_SUPERVISOR_APPROVAL";
    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_RESOLVED = "RESOLVED";

    private static final List<String> COMPANY_FIELD_ORDER = List.of(
            "development_history",
            "park_introduction",
            "incubation_platform",
            "subsidiary_overview",
            "stock_info",
            "core_manufacturing_capability",
            "honors_awards"
    );
    private static final List<String> PRODUCT_FIELD_ORDER = List.of(
            "owner_company_id",
            "product_owner_type",
            "lifecycle_stage",
            "target_market",
            "pipeline_layout",
            "indication_content",
            "core_selling_points",
            "model_specification"
    );
    private static final String OWNER_COMPANY_LABEL = "瑛泰医疗";
    private static final String OWNER_TYPE_YINGTAI_CODE = "YINGTAI";
    private static final String OWNER_TYPE_SUBSIDIARY_CODE = "SUBSIDIARY";
    private static final String OWNER_TYPE_YINGTAI_TEXT = "盈泰产品";
    private static final String OWNER_TYPE_SUBSIDIARY_TEXT = "子公司产品";
    private static final String LIFECYCLE_REGISTERED_CODE = "REGISTERED";
    private static final String LIFECYCLE_REGISTERED_TEXT = "已注册";
    private static final String LIFECYCLE_R_AND_D_CODE = "R_AND_D";
    private static final String LIFECYCLE_R_AND_D_TEXT = "研发中";
    private static final List<String> PRODUCT_IMPORT_FIELD_KEYS = List.of(
            "product_owner_type",
            "lifecycle_stage",
            "target_market",
            "pipeline_layout",
            "indication_content",
            "core_selling_points",
            "model_specification",
            "registration_certificate",
            "clinical_effect",
            "fim_status"
    );

    private final ShowroomPersistentContentService contentService;
    private final ShowroomProductCommentService commentService;
    private final ShowroomProductCoverImageService productCoverImageService;
    private final ShowroomNarrationOperations narrationService;
    private final ShowroomCompanyNarrationCodexService narrationCodexService;
    private final ShowroomCompanyNarrationTranslationService narrationTranslationService;
    private final ShowroomProductNarrationCodexService productNarrationCodexService;
    private final ShowroomPreviewAssetVersionMapper previewAssetVersionMapper;
    private final FileMapper fileMapper;
    private final AiTtsAliyunNlsCredentialService aliyunNlsCredentialService;
    private final YudaoAiProperties yudaoAiProperties;
    private final ShowroomProductRevisionRelationMapper productRevisionRelationMapper;
    private final ShowroomChangeRequestMapper changeRequestMapper;
    private final ShowroomAssignmentService assignmentService;

    @Autowired
    public ShowroomApiRuntime(ShowroomPersistentContentService contentService,
                              ShowroomProductCommentService commentService,
                              ShowroomProductCoverImageService productCoverImageService,
                              ShowroomPersistentNarrationService narrationService,
                              ShowroomCompanyNarrationCodexService narrationCodexService,
                              ShowroomCompanyNarrationTranslationService narrationTranslationService,
                              ShowroomProductNarrationCodexService productNarrationCodexService,
                              ShowroomPreviewAssetVersionMapper previewAssetVersionMapper,
                              FileMapper fileMapper,
                              AiTtsAliyunNlsCredentialService aliyunNlsCredentialService,
                              YudaoAiProperties yudaoAiProperties,
                              ShowroomProductRevisionRelationMapper productRevisionRelationMapper,
                              ShowroomChangeRequestMapper changeRequestMapper,
                              ShowroomAssignmentService assignmentService) {
        this.contentService = contentService;
        this.commentService = commentService;
        this.productCoverImageService = productCoverImageService;
        this.narrationService = narrationService;
        this.narrationCodexService = narrationCodexService;
        this.narrationTranslationService = narrationTranslationService;
        this.productNarrationCodexService = productNarrationCodexService;
        this.previewAssetVersionMapper = previewAssetVersionMapper;
        this.fileMapper = fileMapper;
        this.aliyunNlsCredentialService = aliyunNlsCredentialService;
        this.yudaoAiProperties = yudaoAiProperties;
        this.productRevisionRelationMapper = productRevisionRelationMapper;
        this.changeRequestMapper = changeRequestMapper;
        this.assignmentService = assignmentService;
    }

    public ShowroomCompanyRevision saveCompanyDraft(ShowroomAdminController.CompanyDraftReqVO req) {
        return contentService.saveCompanyDraft(new ShowroomCompanyDraft(req.companyId(), req.companyType(),
                req.displayName(), req.displayNameEn(),
                requireMap(req.fields(), "SHOWROOM_REQUIRED_FIELD_MISSING: company fields are required")));
    }

    public ShowroomAdminController.CompanyCurrentRespVO publishCompany(ShowroomAdminController.CompanyDraftReqVO req,
                                                                       Long operatorUserId) {
        ShowroomCompanyRevision draft = saveCompanyDraft(req);
        ShowroomCompanyRevision published = contentService.publishCompanyRevision(draft.revisionId(), operatorUserId);
        ShowroomCompanySnapshot snapshot = contentService.getCompany(published.companyId());
        return new ShowroomAdminController.CompanyCurrentRespVO(published.companyId(), published.revisionId(),
                published.revisionNo(), published.status(), published.fields(), snapshot.companyType(),
                snapshot.displayName(), snapshot.displayNameEn(), snapshot.live());
    }

    public ShowroomAdminController.CompanyCurrentRespVO getCompanyCurrent() {
        ShowroomCompanyRevision revision = contentService.findCurrentOrLatestCompanyRevision().orElse(null);
        if (revision == null) {
            return new ShowroomAdminController.CompanyCurrentRespVO(0L, null, 0, "DRAFT", Map.of(),
                    null, null, null, false);
        }
        ShowroomCompanySnapshot snapshot = contentService.getCompany(revision.companyId());
        return new ShowroomAdminController.CompanyCurrentRespVO(revision.companyId(), revision.revisionId(),
                revision.revisionNo(), revision.status(), revision.fields(), snapshot.companyType(),
                snapshot.displayName(), snapshot.displayNameEn(), snapshot.live());
    }

    public ShowroomAdminController.CompanyNarrationScriptGenerateRespVO generateCompanyNarrationScript(
            ShowroomAdminController.CompanyNarrationScriptGenerateReqVO req) {
        ShowroomCompanySnapshot company = contentService.getCompany(requireId(req.companyId(),
                "SHOWROOM_TARGET_NOT_FOUND: company id is required"));
        Long sourceRevisionId = requireId(req.sourceRevisionId(),
                "SHOWROOM_TARGET_NOT_FOUND: company source revision id is required");
        ShowroomCompanyRevision sourceRevision = contentService.getCompanyRevision(sourceRevisionId);
        if (!sourceRevision.companyId().equals(company.companyId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company narration source revision mismatch");
        }
        String companyType = requireText(req.companyType(),
                "SHOWROOM_SCRIPT_GENERATION_FAILED: company type is required");
        String displayName = requireText(req.displayName(),
                "SHOWROOM_SCRIPT_GENERATION_FAILED: company display name is required");
        Map<String, String> fields = requireMap(req.fields(),
                "SHOWROOM_SCRIPT_GENERATION_FAILED: company fields are required");
        int targetLength = requirePositiveInt(req.targetLength(),
                "SHOWROOM_SCRIPT_GENERATION_FAILED: company narration target length is required");
        String introTextZh = narrationCodexService.generateScript(companyType, displayName, fields, targetLength);
        String introTextEn = narrationTranslationService.translateZhToEn(introTextZh);
        return new ShowroomAdminController.CompanyNarrationScriptGenerateRespVO(company.companyId(), sourceRevisionId,
                introTextZh, introTextEn);
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomAdminController.CompanyNarrationGenerateRespVO generateCompanyNarrationAudio(
            ShowroomAdminController.CompanyNarrationGenerateReqVO req) {
        ShowroomCompanySnapshot company = contentService.getCompany(requireId(req.companyId(),
                "SHOWROOM_TARGET_NOT_FOUND: company id is required"));
        Long sourceRevisionId = requireId(req.sourceRevisionId(),
                "SHOWROOM_TARGET_NOT_FOUND: company source revision id is required");
        ShowroomCompanyRevision sourceRevision = contentService.getCompanyRevision(sourceRevisionId);
        if (!sourceRevision.companyId().equals(company.companyId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company narration source revision mismatch");
        }
        String introTextZh = requireText(req.introTextZh(),
                "SHOWROOM_SCRIPT_MISSING: company narration introduction text is required");
        String introTextEn = requireText(req.introTextEn(),
                "SHOWROOM_SCRIPT_MISSING: company narration English introduction text is required");

        ShowroomNarrationVersion zhDraft = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.COMPANY, company.companyId(), sourceRevisionId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH, introTextZh, false));
        ShowroomNarrationVersion enDraft = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.COMPANY, company.companyId(), sourceRevisionId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.EN, introTextEn, true));

        ShowroomNarrationVersion generatedZh = narrationService.generateAudio(zhDraft.id());
        ShowroomNarrationVersion generatedEn = narrationService.generateAudio(enDraft.id());

        return new ShowroomAdminController.CompanyNarrationGenerateRespVO(company.companyId(), sourceRevisionId,
                introTextZh, introTextEn, toCompanyNarrationVersionResp(generatedZh),
                toCompanyNarrationVersionResp(generatedEn), nullToEmpty(generatedZh.voice()));
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomAdminController.CompanyNarrationPublishRespVO publishCompanyNarration(
            ShowroomAdminController.CompanyNarrationPublishReqVO req) {
        ShowroomNarrationVersion zhNarration = narrationService.version(requireId(req.zhNarrationVersionId(),
                "SHOWROOM_TARGET_NOT_FOUND: zh narration version id is required"));
        ShowroomNarrationVersion enNarration = narrationService.version(requireId(req.enNarrationVersionId(),
                "SHOWROOM_TARGET_NOT_FOUND: en narration version id is required"));
        validateCompanyNarrationPublishPair(zhNarration, enNarration);
        ShowroomNarrationVersion publishedZh = narrationService.publishDirectly(zhNarration.id());
        ShowroomNarrationVersion publishedEn = narrationService.publishDirectly(enNarration.id());
        return new ShowroomAdminController.CompanyNarrationPublishRespVO(publishedZh.key().targetId(),
                publishedZh.id(), publishedEn.id());
    }

    public ShowroomProductRevision saveProductDraft(ShowroomAdminController.ProductDraftReqVO req) {
        return contentService.saveProductDraft(new ShowroomProductDraft(req.productId(), req.productCode(),
                req.nameCn(), req.nameEn(), requireMap(req.fields(),
                "SHOWROOM_REQUIRED_FIELD_MISSING: product fields are required")));
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomAdminController.ProductDetailRespVO publishProduct(ShowroomAdminController.ProductPublishReqVO req,
                                                                     Long operatorUserId) {
        ShowroomProductRevision savedDraft = saveProductDraft(new ShowroomAdminController.ProductDraftReqVO(
                req.productId(), req.productCode(), req.nameCn(), req.nameEn(), req.fields()));
        publishProductNarrationIfNeeded(savedDraft.productId(), savedDraft.revisionId(),
                req.narrationScriptText(), req.narrationGeneratedByAi());
        ShowroomProductRevision published = contentService.publishProductRevision(savedDraft.revisionId(),
                operatorUserId);
        assignmentService.markWholeProductAssignmentDirectPublished(published.productId(), operatorUserId,
                published.revisionId());
        return buildProductDetail(contentService.getProduct(published.productId()), published, true);
    }

    public ShowroomAdminController.ProductNarrationGenerateRespVO generateProductNarrationAudio(Long productId) {
        Long resolvedProductId = requireId(productId, "SHOWROOM_TARGET_NOT_FOUND: product id is required");
        ShowroomNarrationVersion latestZh = requireLatestNarrationForAudio(resolvedProductId, ShowroomNarrationLanguage.ZH);
        ShowroomNarrationVersion latestEn = requireLatestNarrationForAudio(resolvedProductId, ShowroomNarrationLanguage.EN);

        ShowroomNarrationVersion generatedZh = narrationService.generateAudio(latestZh.id());
        ShowroomNarrationVersion generatedEn = narrationService.generateAudio(latestEn.id());

        return new ShowroomAdminController.ProductNarrationGenerateRespVO(resolvedProductId, generatedZh.id(),
                generatedEn.id(), nullToEmpty(generatedZh.voice()));
    }

    public ShowroomNarrationVersion generateProductNarrationScript(Long productId) {
        Long resolvedProductId = requireId(productId, "SHOWROOM_TARGET_NOT_FOUND: product id is required");
        ShowroomProductSnapshot snapshot = contentService.getProduct(resolvedProductId);
        ShowroomProductRevision revision = contentService.getCurrentOrLatestProductRevision(resolvedProductId);
        String generatedScript = productNarrationCodexService.generateScript(snapshot, revision);
        ShowroomNarrationVersion generatedZh = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.PRODUCT, resolvedProductId, revision.revisionId(),
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH, generatedScript, true));
        String translatedScript = productNarrationCodexService.translateZhToEn(generatedZh.scriptText());
        narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.PRODUCT, resolvedProductId, revision.revisionId(),
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.EN, translatedScript, true));
        return generatedZh;
    }

    public ShowroomAdminController.ProductCoverGenerateRespVO generateProductCoverImage(
            ShowroomAdminController.ProductCoverGenerateReqVO req, Long operatorUserId) {
        Long productId = requireId(req.productId(), "SHOWROOM_TARGET_NOT_FOUND: product id is required");
        ShowroomProductRevision revision = contentService.getLatestProductRevision(productId);
        String approvalStatus = resolveProductStatus(productId, revision);
        if (!isApprovedProductStatus(approvalStatus)) {
            throw new IllegalStateException(
                    "SHOWROOM_COVER_GENERATION_NOT_APPROVED: 需要产品基础信息经过审核之后才可以AI生成封面");
        }
        String coverImage = generateAndPublishSingleProductCoverImage(
                productId,
                operatorUserId,
                requireText(req.productCode(), "SHOWROOM_COVER_GENERATION_FAILED: product code is required"),
                requireText(req.nameCn(), "SHOWROOM_COVER_GENERATION_FAILED: product chinese name is required"),
                requireText(req.nameEn(), "SHOWROOM_COVER_GENERATION_FAILED: product english name is required"),
                requireMap(req.fields(), "SHOWROOM_COVER_GENERATION_FAILED: product fields are required"));
        return new ShowroomAdminController.ProductCoverGenerateRespVO(coverImage);
    }

    public ShowroomAdminController.ProductBatchGenerateRespVO batchGenerateProductNarrationAudio(
            ShowroomAdminController.ProductBatchGenerateReqVO req) {
        List<ShowroomAdminController.ProductPageRespVO> matchedRows = listProductsForBatch(req);
        List<ShowroomAdminController.ProductPageRespVO> publishedRows = matchedRows.stream()
                .filter(row -> STATUS_PUBLISHED.equalsIgnoreCase(row.revision().status()))
                .toList();
        List<ShowroomAdminController.ProductBatchGenerateFailureRespVO> failures = new ArrayList<>();
        int succeededCount = 0;
        for (ShowroomAdminController.ProductPageRespVO row : publishedRows) {
            try {
                generateAndPublishProductNarrationAudio(row.productId());
                succeededCount++;
            } catch (RuntimeException exception) {
                failures.add(toBatchFailure(row, exception));
            }
        }
        return new ShowroomAdminController.ProductBatchGenerateRespVO(matchedRows.size(), publishedRows.size(),
                matchedRows.size() - publishedRows.size(), succeededCount, failures.size(), List.copyOf(failures));
    }

    public ShowroomAdminController.ProductBatchGenerateRespVO batchGenerateProductCoverImage(
            ShowroomAdminController.ProductBatchGenerateReqVO req, Long operatorUserId) {
        List<ShowroomAdminController.ProductPageRespVO> matchedRows = listProductsForBatch(req);
        List<ShowroomAdminController.ProductPageRespVO> publishedRows = matchedRows.stream()
                .filter(row -> STATUS_PUBLISHED.equalsIgnoreCase(row.revision().status()))
                .toList();
        List<ShowroomAdminController.ProductBatchGenerateFailureRespVO> failures = new ArrayList<>();
        int succeededCount = 0;
        for (ShowroomAdminController.ProductPageRespVO row : publishedRows) {
            try {
                generateAndPublishProductCoverImage(row.productId(), operatorUserId);
                succeededCount++;
            } catch (RuntimeException exception) {
                failures.add(toBatchFailure(row, exception));
            }
        }
        return new ShowroomAdminController.ProductBatchGenerateRespVO(matchedRows.size(), publishedRows.size(),
                matchedRows.size() - publishedRows.size(), succeededCount, failures.size(), List.copyOf(failures));
    }

    public List<ShowroomAdminController.ProductPageRespVO> listProducts() {
        return contentService.listProducts().stream()
                .map(snapshot -> toProductPageRow(snapshot, true))
                .toList();
    }

    public PageResult<ShowroomAdminController.ProductPageRespVO> listProducts(ShowroomAdminController.PageQueryReqVO req) {
        List<ShowroomAdminController.ProductPageRespVO> rows = contentService.listProducts().stream()
                .map(snapshot -> toProductPageRow(snapshot, true))
                .filter(row -> matchesProduct(row, req))
                .toList();
        return pageResult(rows, req.pageNo(), req.pageSize());
    }

    public PageResult<ShowroomAdminController.ProductPageRespVO> listProducts(ShowroomAdminController.PageQueryReqVO req,
                                                                               Set<Long> visibleProductIds,
                                                                               Set<Long> editableProductIds) {
        List<ShowroomAdminController.ProductPageRespVO> rows = contentService.listProducts().stream()
                .filter(snapshot -> visibleProductIds.contains(snapshot.productId()))
                .map(snapshot -> toProductPageRow(snapshot, editableProductIds.contains(snapshot.productId())))
                .filter(row -> matchesProduct(row, req))
                .toList();
        return pageResult(rows, req.pageNo(), req.pageSize());
    }

    public List<ShowroomProductExcelVO> listProductExcelRows(ShowroomAdminController.PageQueryReqVO req) {
        return contentService.listProducts().stream()
                .map(snapshot -> toProductPageRow(snapshot, true))
                .filter(row -> matchesProduct(row, req))
                .map(this::toProductExcelRow)
                .toList();
    }

    public List<ShowroomProductExcelVO> listProductExcelRows(ShowroomAdminController.PageQueryReqVO req,
                                                             Set<Long> visibleProductIds,
                                                             Set<Long> editableProductIds) {
        return contentService.listProducts().stream()
                .filter(snapshot -> visibleProductIds.contains(snapshot.productId()))
                .map(snapshot -> toProductPageRow(snapshot, editableProductIds.contains(snapshot.productId())))
                .filter(row -> matchesProduct(row, req))
                .map(this::toProductExcelRow)
                .toList();
    }

    public List<ShowroomProductExcelVO> buildProductImportTemplateRows() {
        return List.of(ShowroomProductExcelVO.builder()
                .productCode("YT-EXCEL-001")
                .nameCn("示例产品")
                .nameEn("Sample Product")
                .ownerCompanyName(OWNER_COMPANY_LABEL)
                .productOwnerType(OWNER_TYPE_YINGTAI_TEXT)
                .lifecycleStage(LIFECYCLE_REGISTERED_TEXT)
                .targetMarket("示例目标市场")
                .pipelineLayout("示例管线布局")
                .indicationContent("示例适应症")
                .coreSellingPoints("示例核心卖点")
                .modelSpecification("示例型号规格")
                .registrationCertificate("示例注册证")
                .clinicalEffect("示例临床效果")
                .fimStatus("示例FIM状态")
                .build());
    }

    public void deleteProduct(Long productId) {
        contentService.deleteProduct(productId);
    }

    public ShowroomAdminController.ProductDetailRespVO getProductDetail(Long productId, Long revisionId,
                                                                        boolean editable) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        ShowroomProductRevision latestRevision = contentService.getLatestProductRevision(productId);
        ShowroomProductRevision targetRevision = resolveTargetProductRevision(productId, revisionId, latestRevision);
        boolean revisionEditable = editable && latestRevision.revisionId().equals(targetRevision.revisionId());
        return buildProductDetail(snapshot, targetRevision, revisionEditable);
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomAdminController.ShowroomProductImportRespVO importProductExcel(List<ShowroomProductExcelVO> rows,
                                                                                  Long operatorUserId) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalStateException("SHOWROOM_REQUIRED_FIELD_MISSING: 产品导入文件不能为空");
        }
        Map<String, ShowroomProductSnapshot> productsByCode = new LinkedHashMap<>();
        for (ShowroomProductSnapshot snapshot : contentService.listProducts()) {
            productsByCode.put(snapshot.productCode(), snapshot);
        }

        List<String> successProductCodes = new ArrayList<>();
        List<String> skippedProductCodes = new ArrayList<>();
        List<ShowroomAdminController.ShowroomProductImportFailureRespVO> failures = new ArrayList<>();

        for (int index = 0; index < rows.size(); index++) {
            ShowroomProductExcelVO row = rows.get(index);
            int rowNo = index + 2;
            String productCode = normalizeExcelCell(row == null ? null : row.getProductCode());
            try {
                validateImportRow(row, rowNo);
                ShowroomProductSnapshot snapshot = productsByCode.get(productCode);
                if (snapshot == null) {
                    throw new IllegalStateException("产品编码不存在，无法导入发布");
                }
                ShowroomProductRevision latestRevision = contentService.getLatestProductRevision(snapshot.productId());
                ShowroomProductRevision displayRevision = resolveDisplayProductRevision(snapshot, latestRevision);
                ShowroomAdminController.ProductDetailRespVO currentDetail = buildProductDetail(snapshot,
                        displayRevision, latestRevision.revisionId().equals(displayRevision.revisionId()));
                ShowroomAdminController.ProductDraftReqVO importDraft = buildImportDraft(row, currentDetail);
                if (!hasImportChanges(currentDetail, importDraft)) {
                    skippedProductCodes.add(productCode);
                    continue;
                }
                ShowroomProductRevision savedDraft = contentService.saveProductDraft(new ShowroomProductDraft(
                        importDraft.productId(), importDraft.productCode(), importDraft.nameCn(),
                        importDraft.nameEn(), importDraft.fields()));
                ShowroomProductRevision published = contentService.publishProductRevision(savedDraft.revisionId(),
                        operatorUserId);
                assignmentService.markWholeProductAssignmentDirectPublished(published.productId(), operatorUserId,
                        published.revisionId());
                successProductCodes.add(productCode);
            } catch (RuntimeException exception) {
                failures.add(new ShowroomAdminController.ShowroomProductImportFailureRespVO(
                        rowNo, productCode, exception.getMessage()));
            }
        }

        return new ShowroomAdminController.ShowroomProductImportRespVO(
                rows.size(),
                successProductCodes.size(),
                skippedProductCodes.size(),
                failures.size(),
                List.copyOf(successProductCodes),
                List.copyOf(skippedProductCodes),
                List.copyOf(failures)
        );
    }

    public ShowroomHall createHall(ShowroomAdminController.HallSaveReqVO req) {
        return contentService.createHall(req.hallCode(), req.name(), req.nameEn(),
                req.description(), req.descriptionEn());
    }

    public ShowroomHall updateHall(ShowroomAdminController.HallUpdateReqVO req) {
        return contentService.updateHall(req.hallId(), req.name(), req.nameEn(),
                req.description(), req.descriptionEn());
    }

    public ShowroomHall updateHallProductMapping(ShowroomAdminController.HallMappingReqVO req) {
        List<ShowroomHallProductMapping> mappings = requireList(req.products(),
                "SHOWROOM_REQUIRED_FIELD_MISSING: hall product mappings are required")
                .stream()
                .map(item -> new ShowroomHallProductMapping(item.productId(), item.displayOrder()))
                .toList();
        return contentService.replaceHallProductMappings(req.hallId(), mappings);
    }

    public List<ShowroomAdminController.HallPageRespVO> listHalls() {
        return contentService.listHalls().stream()
                .map(this::toHallPageRow)
                .toList();
    }

    public List<ShowroomAdminController.HallPageRespVO> listHalls(ShowroomAdminController.PageQueryReqVO req) {
        List<ShowroomAdminController.HallPageRespVO> halls = contentService.listHalls().stream()
                .filter(hall -> matchesHall(hall, req.keyword()))
                .map(this::toHallPageRow)
                .toList();
        return page(halls, req.pageNo(), req.pageSize());
    }

    public void deleteHall(Long hallId) {
        contentService.deleteHall(hallId);
    }

    public List<ShowroomAdminController.VersionHistoryRespVO> versionHistory(String targetType, Long targetId) {
        Map<Long, List<ShowroomVersionAudit>> auditsByRevision = new LinkedHashMap<>();
        for (ShowroomVersionAudit audit : contentService.versionAudits(targetType, targetId)) {
            auditsByRevision.computeIfAbsent(audit.revisionId(), ignored -> new ArrayList<>()).add(audit);
        }
        return auditsByRevision.entrySet().stream()
                .map(entry -> toVersionHistory(targetType, entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(ShowroomAdminController.VersionHistoryRespVO::revisionNo,
                        Comparator.nullsLast(Integer::compareTo)).reversed())
                .toList();
    }

    public ShowroomNarrationVersion getNarration(String targetType, Long targetId, String audienceType,
                                                 String language) {
        return narrationService.latest(new ShowroomNarrationKey(
                        ShowroomNarrationTargetType.valueOf(targetType), targetId,
                        ShowroomNarrationAudienceType.valueOf(audienceType), ShowroomNarrationLanguage.valueOf(language)))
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
        if (!req.manualConfirmed()) {
            throw new IllegalStateException(
                    "SHOWROOM_MANUAL_CONFIRMATION_REQUIRED: narration assets must be manually confirmed before submit");
        }
        return narrationService.submit(req.narrationVersionId());
    }

    public ShowroomNarrationVersion supervisorApproveNarration(ShowroomAdminController.NarrationApprovalReqVO req) {
        return narrationService.supervisorApprove(req.narrationVersionId(), req.reviewerUserId());
    }

    public ShowroomNarrationVersion gaoxinApproveNarration(ShowroomAdminController.NarrationApprovalReqVO req) {
        return narrationService.gaoxinApprove(req.narrationVersionId(), req.reviewerUserId());
    }

    public ShowroomNarrationVersion publishNarration(ShowroomAdminController.NarrationPublishReqVO req) {
        return narrationService.publish(req.narrationVersionId());
    }

    public ShowroomAdminController.NarrationTtsDefaultsRespVO getNarrationTtsDefaults() {
        AiTtsAliyunNlsCredentialService.VoiceStatus voiceStatus =
                aliyunNlsCredentialService.getVoiceStatus(yudaoAiProperties.getTts());
        AiTtsAliyunNlsCredentialService.AppKeyStatus appKeyStatus =
                aliyunNlsCredentialService.getAppKeyStatus(yudaoAiProperties.getTts());
        AiTtsAliyunNlsCredentialService.AccessTokenStatus tokenStatus =
                aliyunNlsCredentialService.getAccessTokenStatus(yudaoAiProperties.getTts());
        return new ShowroomAdminController.NarrationTtsDefaultsRespVO(voiceStatus.voice(),
                voiceStatus.saved(), voiceStatus.configured(), voiceStatus.source(), appKeyStatus.saved(),
                appKeyStatus.configured(), appKeyStatus.source(), appKeyStatus.maskedAppKey(),
                tokenStatus.saved(), tokenStatus.configured(), tokenStatus.source(), tokenStatus.maskedAccessToken());
    }

    public boolean saveNarrationTtsDefaultVoice(String voice) {
        aliyunNlsCredentialService.saveVoice(voice);
        return true;
    }

    public boolean saveNarrationTtsDefaultToken(String accessToken) {
        aliyunNlsCredentialService.saveAccessToken(accessToken);
        return true;
    }

    public boolean saveNarrationTtsDefaultAppKey(String appKey) {
        aliyunNlsCredentialService.saveAppKey(appKey);
        return true;
    }

    public ShowroomDisplayController.HomePayload displayHome() {
        ShowroomCompanyRevision company = contentService.requireCurrentCompanyRevision();
        List<ShowroomDisplayController.DisplayCard> hallEntries = contentService.listHalls().stream()
                .map(hall -> new ShowroomDisplayController.DisplayCard(hall.hallId(), hall.name(), "",
                        false, previewImageUrl(TARGET_HALL, hall.hallId())))
                .toList();
        return new ShowroomDisplayController.HomePayload(companySummary(company), hallEntries,
                narrationSummary(TARGET_COMPANY, company.companyId()));
    }

    public ShowroomDisplayController.CompanyPayload displayCompany() {
        ShowroomCompanyRevision company = contentService.requireCurrentCompanyRevision();
        ShowroomCompanySnapshot snapshot = contentService.getCompany(company.companyId());
        AppConfigNarrationPair narrations = requireLiveNarrationPair(ShowroomNarrationTargetType.COMPANY,
                company.companyId(), company.revisionId(), "company");
        return new ShowroomDisplayController.CompanyPayload(snapshot.displayName(),
                snapshot.displayNameEn(),
                narrations.zh().scriptText(),
                narrations.en().scriptText(),
                requirePreviewImageUrl(TARGET_COMPANY, company.companyId(), company.revisionId(), "company"),
                companyFields(company.fields()), narrationSummary(TARGET_COMPANY, company.companyId()));
    }

    public ShowroomDisplayController.AppConfigPayload displayAppConfig() {
        ShowroomCompanyRevision companyRevision = contentService.requireCurrentCompanyRevision();
        ShowroomCompanySnapshot companySnapshot = contentService.getCompany(companyRevision.companyId());
        return new ShowroomDisplayController.AppConfigPayload(
                toAppConfigCompany(companySnapshot, companyRevision),
                contentService.listHalls().stream()
                        .map(this::toAppConfigShowroom)
                        .toList());
    }

    public ShowroomDisplayController.HallPayload displayHall(Long hallId) {
        ShowroomHall hall = contentService.getHall(hallId);
        List<ShowroomDisplayController.DisplayCard> productCards = hall.productMappings().stream()
                .map(mapping -> productCard(mapping.productId()))
                .toList();
        return new ShowroomDisplayController.HallPayload(new ShowroomDisplayController.HallInfo(hall.hallId(),
                hall.name(), hall.description()), productCards, List.of(), narrationSummary(TARGET_HALL, hall.hallId()));
    }

    public ShowroomDisplayController.ProductPayload displayProduct(Long productId) {
        ShowroomProductRevision revision = contentService.getCurrentOrLatestProductRevision(productId);
        return new ShowroomDisplayController.ProductPayload(productCard(productId), productFields(revision),
                narrationSummary(TARGET_PRODUCT, productId));
    }

    public ShowroomDisplayController.NarrationPayload displayNarration(String targetType, Long targetId,
                                                                       String audienceType, String language) {
        ShowroomNarrationVersion version = narrationService.live(new ShowroomNarrationKey(
                ShowroomNarrationTargetType.valueOf(targetType), targetId,
                ShowroomNarrationAudienceType.valueOf(audienceType), ShowroomNarrationLanguage.valueOf(language)))
                .orElseThrow(() -> new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: live narration not found"));
        return new ShowroomDisplayController.NarrationPayload(version.scriptText(), fileUrl(version.audioFileId()));
    }

    private ShowroomDisplayController.AppConfigCompany toAppConfigCompany(ShowroomCompanySnapshot snapshot,
                                                                          ShowroomCompanyRevision revision) {
        AppConfigNarrationPair narrations = requireLiveNarrationPair(ShowroomNarrationTargetType.COMPANY,
                revision.companyId(), revision.revisionId(), "company");
        return new ShowroomDisplayController.AppConfigCompany(revision.companyId(),
                requireText(snapshot.displayName(), "SHOWROOM_REQUIRED_FIELD_MISSING: company display name is required"),
                requireText(snapshot.displayNameEn(),
                        "SHOWROOM_REQUIRED_FIELD_MISSING: company display name_en is required"),
                requirePreviewImageUrl(TARGET_COMPANY, revision.companyId(), revision.revisionId(), "company"),
                narrations.zh().scriptText(), narrations.en().scriptText(),
                fileUrl(narrations.zh().audioFileId()), fileUrl(narrations.en().audioFileId()),
                companyFields(revision.fields()));
    }

    private ShowroomDisplayController.AppConfigShowroom toAppConfigShowroom(ShowroomHall hall) {
        List<ShowroomDisplayController.AppConfigProduct> products = requireList(hall.productMappings(),
                "SHOWROOM_TARGET_NOT_FOUND: hall product mappings are required for app config")
                .stream()
                .map(mapping -> toAppConfigProduct(mapping.productId()))
                .toList();
        return new ShowroomDisplayController.AppConfigShowroom(hall.hallId(),
                requireText(hall.hallCode(), "SHOWROOM_REQUIRED_FIELD_MISSING: hall code is required"),
                requireText(hall.name(), "SHOWROOM_REQUIRED_FIELD_MISSING: hall name is required"),
                requireText(hall.nameEn(), "SHOWROOM_REQUIRED_FIELD_MISSING: hall name_en is required"),
                nullToEmpty(hall.description()),
                nullToEmpty(hall.descriptionEn()),
                requirePreviewImageUrl(TARGET_HALL, hall.hallId(), null, "hall"),
                products);
    }

    private ShowroomDisplayController.AppConfigProduct toAppConfigProduct(Long productId) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        ShowroomProductRevision revision = contentService.requireCurrentProductRevision(productId);
        AppConfigNarrationPair narrations = requireLiveNarrationPair(ShowroomNarrationTargetType.PRODUCT,
                productId, revision.revisionId(), "product");
        return new ShowroomDisplayController.AppConfigProduct(productId,
                requireText(snapshot.productCode(), "SHOWROOM_REQUIRED_FIELD_MISSING: product code is required"),
                requireText(revision.nameCn(), "SHOWROOM_REQUIRED_FIELD_MISSING: product name_cn is required"),
                requireText(revision.nameEn(), "SHOWROOM_REQUIRED_FIELD_MISSING: product name_en is required"),
                requirePreviewImageUrl(TARGET_PRODUCT, productId, revision.revisionId(), "product"),
                narrations.zh().scriptText(), narrations.en().scriptText(),
                fileUrl(narrations.zh().audioFileId()), fileUrl(narrations.en().audioFileId()));
    }

    private ShowroomAdminController.ProductPageRespVO toProductPageRow(ShowroomProductSnapshot snapshot,
                                                                       boolean editable) {
        ShowroomProductRevision latestRevision = contentService.getLatestProductRevision(snapshot.productId());
        ShowroomProductRevision displayRevision = resolveDisplayProductRevision(snapshot, latestRevision);
        ShowroomAdminController.ProductDetailRespVO detail = buildProductDetail(snapshot, latestRevision, editable);
        ShowroomAdminController.ProductDetailRespVO displayDetail = buildProductDetail(snapshot, displayRevision,
                editable && latestRevision.revisionId().equals(displayRevision.revisionId()));
        return new ShowroomAdminController.ProductPageRespVO(snapshot.productId(), snapshot.productCode(),
                displayDetail.currentRevisionId(), displayDetail.incomplete(), displayDetail.live(), detail,
                displayDetail, latestNarrationSummary(snapshot.productId(), displayRevision.revisionId()), editable);
    }

    private ShowroomAdminController.ProductDetailRespVO buildProductDetail(ShowroomProductSnapshot snapshot,
                                                                          ShowroomProductRevision revision,
                                                                          boolean editable) {
        List<ShowroomProductComment> comments = commentService.pageByProduct(snapshot.productId(), null, null, null);
        return new ShowroomAdminController.ProductDetailRespVO(snapshot.productId(), snapshot.productCode(),
                snapshot.currentRevisionId().orElse(revision.revisionId()), revision.incomplete(), snapshot.live(),
                revision.revisionId(), revision.revisionNo(), resolveProductStatus(snapshot.productId(), revision),
                revision.nameCn(), revision.nameEn(), revision.fields(), relatedProductIds(revision.revisionId()),
                discussionSummary(comments), narrationAvailabilities(ShowroomNarrationTargetType.PRODUCT,
                snapshot.productId()), activeProductAssignment(snapshot.productId()), editable);
    }

    private ShowroomProductExcelVO toProductExcelRow(ShowroomAdminController.ProductPageRespVO row) {
        Map<String, String> fields = row.displayRevision().fields();
        return ShowroomProductExcelVO.builder()
                .productCode(row.productCode())
                .nameCn(row.displayRevision().nameCn())
                .nameEn(row.displayRevision().nameEn())
                .ownerCompanyName(OWNER_COMPANY_LABEL)
                .productOwnerType(resolveProductOwnerTypeExcelText(fields.get("product_owner_type")))
                .lifecycleStage(resolveLifecycleStageExcelText(fields.get("lifecycle_stage")))
                .targetMarket(nullToEmpty(fields.get("target_market")))
                .pipelineLayout(nullToEmpty(fields.get("pipeline_layout")))
                .indicationContent(nullToEmpty(fields.get("indication_content")))
                .coreSellingPoints(nullToEmpty(fields.get("core_selling_points")))
                .modelSpecification(nullToEmpty(fields.get("model_specification")))
                .registrationCertificate(nullToEmpty(fields.get("registration_certificate")))
                .clinicalEffect(nullToEmpty(fields.get("clinical_effect")))
                .fimStatus(nullToEmpty(fields.get("fim_status")))
                .build();
    }

    private ShowroomAdminController.ProductDraftReqVO buildImportDraft(ShowroomProductExcelVO row,
                                                                       ShowroomAdminController.ProductDetailRespVO currentDetail) {
        String ownerCompanyId = normalizeExcelCell(currentDetail.fields().get("owner_company_id"));
        if (!hasText(ownerCompanyId)) {
            throw new IllegalStateException("当前产品缺少所属公司，无法导入发布");
        }
        LinkedHashMap<String, String> fields = new LinkedHashMap<>();
        fields.put("owner_company_id", ownerCompanyId);
        fields.put("product_owner_type", parseProductOwnerTypeExcelText(row.getProductOwnerType()));
        fields.put("lifecycle_stage", parseLifecycleStageExcelText(row.getLifecycleStage()));
        fields.put("target_market", normalizeExcelCell(row.getTargetMarket()));
        fields.put("pipeline_layout", normalizeExcelCell(row.getPipelineLayout()));
        fields.put("indication_content", normalizeExcelCell(row.getIndicationContent()));
        fields.put("core_selling_points", normalizeExcelCell(row.getCoreSellingPoints()));
        fields.put("model_specification", normalizeExcelCell(row.getModelSpecification()));
        fields.put("registration_certificate", normalizeExcelCell(row.getRegistrationCertificate()));
        fields.put("clinical_effect", normalizeExcelCell(row.getClinicalEffect()));
        fields.put("fim_status", normalizeExcelCell(row.getFimStatus()));
        fields.put("cover_image", normalizeExcelCell(currentDetail.fields().get("cover_image")));
        return new ShowroomAdminController.ProductDraftReqVO(currentDetail.productId(), currentDetail.productCode(),
                normalizeExcelCell(row.getNameCn()), normalizeExcelCell(row.getNameEn()), fields);
    }

    private boolean hasImportChanges(ShowroomAdminController.ProductDetailRespVO currentDetail,
                                     ShowroomAdminController.ProductDraftReqVO importDraft) {
        if (!nullToEmpty(currentDetail.nameCn()).equals(importDraft.nameCn())) {
            return true;
        }
        if (!nullToEmpty(currentDetail.nameEn()).equals(importDraft.nameEn())) {
            return true;
        }
        for (String fieldKey : PRODUCT_IMPORT_FIELD_KEYS) {
            if (!nullToEmpty(currentDetail.fields().get(fieldKey))
                    .equals(nullToEmpty(importDraft.fields().get(fieldKey)))) {
                return true;
            }
        }
        return false;
    }

    private void validateImportRow(ShowroomProductExcelVO row, int rowNo) {
        if (row == null) {
            throw new IllegalStateException("第 " + rowNo + " 行为空，无法导入");
        }
        requireExcelText(row.getProductCode(), "产品编码", rowNo);
        requireExcelText(row.getNameCn(), "中文名称", rowNo);
        requireExcelText(row.getNameEn(), "英文名称", rowNo);
        requireExcelText(row.getProductOwnerType(), "持证人", rowNo);
        requireExcelText(row.getLifecycleStage(), "生命周期", rowNo);
    }

    private String requireExcelText(String value, String fieldLabel, int rowNo) {
        if (!hasText(value)) {
            throw new IllegalStateException("第 " + rowNo + " 行" + fieldLabel + "不能为空");
        }
        return value.trim();
    }

    private String parseProductOwnerTypeExcelText(String value) {
        String normalized = normalizeExcelCell(value);
        if (!hasText(normalized)) {
            return normalized;
        }
        if (OWNER_TYPE_YINGTAI_CODE.equalsIgnoreCase(normalized)
                || OWNER_TYPE_YINGTAI_TEXT.equals(normalized)
                || "瑛泰产品".equals(normalized)
                || OWNER_COMPANY_LABEL.equals(normalized)) {
            return OWNER_TYPE_YINGTAI_CODE;
        }
        if (OWNER_TYPE_SUBSIDIARY_CODE.equalsIgnoreCase(normalized)
                || OWNER_TYPE_SUBSIDIARY_TEXT.equals(normalized)) {
            return OWNER_TYPE_SUBSIDIARY_CODE;
        }
        throw new IllegalStateException("持证人不支持：" + value);
    }

    private String parseLifecycleStageExcelText(String value) {
        String normalized = normalizeExcelCell(value);
        if (!hasText(normalized)) {
            return normalized;
        }
        if (LIFECYCLE_REGISTERED_CODE.equalsIgnoreCase(normalized) || LIFECYCLE_REGISTERED_TEXT.equals(normalized)) {
            return LIFECYCLE_REGISTERED_CODE;
        }
        if (LIFECYCLE_R_AND_D_CODE.equalsIgnoreCase(normalized) || LIFECYCLE_R_AND_D_TEXT.equals(normalized)) {
            return LIFECYCLE_R_AND_D_CODE;
        }
        throw new IllegalStateException("生命周期不支持：" + value);
    }

    private String resolveProductOwnerTypeExcelText(String value) {
        if (OWNER_TYPE_SUBSIDIARY_CODE.equalsIgnoreCase(nullToEmpty(value))) {
            return OWNER_TYPE_SUBSIDIARY_TEXT;
        }
        if (OWNER_TYPE_YINGTAI_CODE.equalsIgnoreCase(nullToEmpty(value))) {
            return OWNER_TYPE_YINGTAI_TEXT;
        }
        return nullToEmpty(value);
    }

    private String resolveLifecycleStageExcelText(String value) {
        if (LIFECYCLE_R_AND_D_CODE.equalsIgnoreCase(nullToEmpty(value))) {
            return LIFECYCLE_R_AND_D_TEXT;
        }
        if (LIFECYCLE_REGISTERED_CODE.equalsIgnoreCase(nullToEmpty(value))) {
            return LIFECYCLE_REGISTERED_TEXT;
        }
        return nullToEmpty(value);
    }

    private String normalizeExcelCell(String value) {
        return value == null ? "" : value.trim();
    }

    private void publishProductNarrationIfNeeded(Long productId, Long sourceRevisionId,
                                                 String requestedNarrationScriptText,
                                                 boolean narrationGeneratedByAi) {
        String narrationScriptText = hasText(requestedNarrationScriptText)
                ? requireText(requestedNarrationScriptText,
                "SHOWROOM_SCRIPT_MISSING: product narration text is required")
                : liveProductZhNarration(productId)
                .map(ShowroomNarrationVersion::scriptText)
                .filter(ShowroomApiRuntime::hasText)
                .orElse(null);
        if (!hasText(narrationScriptText)) {
            return;
        }
        boolean generatedByAi = hasText(requestedNarrationScriptText) && narrationGeneratedByAi;
        if (!hasText(requestedNarrationScriptText)) {
            generatedByAi = liveProductZhNarration(productId)
                    .map(ShowroomNarrationVersion::generatedByAi)
                    .orElse(false);
        }
        ShowroomNarrationVersion zhDraft = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.PRODUCT, productId, sourceRevisionId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH, narrationScriptText, generatedByAi));
        String translatedScript = requireText(productNarrationCodexService.translateZhToEn(zhDraft.scriptText()),
                "SHOWROOM_SCRIPT_MISSING: translated EN narration script is required");
        ShowroomNarrationVersion enDraft = narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.PRODUCT, productId, sourceRevisionId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.EN, translatedScript, generatedByAi));
        ShowroomNarrationVersion generatedZh = narrationService.generateAudio(zhDraft.id());
        ShowroomNarrationVersion generatedEn = narrationService.generateAudio(enDraft.id());
        narrationService.publishDirectly(generatedZh.id());
        narrationService.publishDirectly(generatedEn.id());
    }

    private java.util.Optional<ShowroomNarrationVersion> liveProductZhNarration(Long productId) {
        return narrationService.live(new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT, productId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH));
    }

    private ShowroomAdminController.HallPageRespVO toHallPageRow(ShowroomHall hall) {
        List<ShowroomAdminController.HallProductMappingReqVO> productMappings = hall.productMappings().stream()
                .map(mapping -> new ShowroomAdminController.HallProductMappingReqVO(mapping.productId(),
                        mapping.displayOrder()))
                .toList();
        return new ShowroomAdminController.HallPageRespVO(hall.hallId(), hall.hallCode(), hall.name(),
                hall.nameEn(), nullToEmpty(hall.description()), nullToEmpty(hall.descriptionEn()),
                productMappings, productMappings.size());
    }

    private ShowroomAdminController.VersionHistoryRespVO toVersionHistory(String targetType, Long revisionId,
                                                                          List<ShowroomVersionAudit> audits) {
        Integer revisionNo;
        String status;
        if (TARGET_COMPANY.equals(targetType)) {
            ShowroomCompanyRevision revision = contentService.getCompanyRevision(revisionId);
            revisionNo = revision.revisionNo();
            status = normalizeApprovalStatus(revision.status());
        } else if (TARGET_PRODUCT.equals(targetType)) {
            ShowroomProductRevision revision = contentService.getProductRevision(revisionId);
            revisionNo = revision.revisionNo();
            status = normalizeApprovalStatus(revision.status());
        } else {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unsupported history target type " + targetType);
        }
        List<ShowroomAdminController.VersionDiffItemRespVO> diffItems = audits.stream()
                .map(audit -> new ShowroomAdminController.VersionDiffItemRespVO(audit.fieldCode(),
                        fieldLabel(targetType, audit.fieldCode()), audit.oldValueJson(), audit.newValueJson(),
                        audit.operatorId(), audit.operatorAction(), audit.createdAt()))
                .toList();
        return new ShowroomAdminController.VersionHistoryRespVO(revisionId, revisionNo, status, diffItems);
    }

    private ShowroomAdminController.DiscussionSummaryRespVO discussionSummary(List<ShowroomProductComment> comments) {
        int total = comments.size();
        int open = (int) comments.stream().filter(comment -> STATUS_OPEN.equals(comment.status())).count();
        int resolved = (int) comments.stream().filter(comment -> STATUS_RESOLVED.equals(comment.status())).count();
        return new ShowroomAdminController.DiscussionSummaryRespVO(total, open, resolved);
    }

    private ShowroomAdminController.LatestNarrationRespVO latestNarrationSummary(Long productId, Long sourceRevisionId) {
        ShowroomNarrationKey key = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT, productId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);
        return narrationService.latest(key, sourceRevisionId)
                .map(version -> {
                    boolean audioReady = version.audioFileId() != null;
                    return new ShowroomAdminController.LatestNarrationRespVO(version.id(),
                            version.key().language().name(), version.key().audienceType().name(),
                            version.status().name(), version.live(), audioReady,
                            audioReady ? fileUrl(version.audioFileId()) : "",
                            audioReady ? nullToEmpty(version.voice()) : "");
                })
                .orElse(null);
    }

    private List<ShowroomAdminController.ProductPageRespVO> listProductsForBatch(
            ShowroomAdminController.ProductBatchGenerateReqVO req) {
        ShowroomAdminController.PageQueryReqVO pageQuery = new ShowroomAdminController.PageQueryReqVO(
                req.keyword(), null, null, null, null, req.lifecycleStage(), req.incompleteStatus(),
                req.approvalStatus(), null);
        return contentService.listProducts().stream()
                .map(snapshot -> {
                    ShowroomProductRevision latestRevision = contentService.getLatestProductRevision(snapshot.productId());
                    ShowroomProductRevision displayRevision = resolveDisplayProductRevision(snapshot, latestRevision);
                    ShowroomAdminController.ProductDetailRespVO detail = buildProductDetail(snapshot, latestRevision, true);
                    ShowroomAdminController.ProductDetailRespVO displayDetail = buildProductDetail(snapshot,
                            displayRevision, latestRevision.revisionId().equals(displayRevision.revisionId()));
                    return new ShowroomAdminController.ProductPageRespVO(snapshot.productId(), snapshot.productCode(),
                            displayDetail.currentRevisionId(), displayDetail.incomplete(), displayDetail.live(),
                            detail, displayDetail, null, true);
                })
                .filter(row -> matchesProduct(row, pageQuery))
                .toList();
    }

    private void generateAndPublishProductNarrationAudio(Long productId) {
        ShowroomProductRevision currentRevision = contentService.requireCurrentProductRevision(productId);
        ShowroomNarrationVersion latestZh = ensureCurrentRevisionZhNarration(productId, currentRevision);
        ShowroomNarrationVersion generatedEnDraft = ensureCurrentRevisionEnNarration(productId, currentRevision, latestZh);
        ShowroomNarrationVersion generatedZh = narrationService.generateAudio(latestZh.id());
        ShowroomNarrationVersion generatedEn = narrationService.generateAudio(generatedEnDraft.id());
        narrationService.publishDirectly(generatedZh.id());
        narrationService.publishDirectly(generatedEn.id());
    }

    private String generateAndPublishSingleProductCoverImage(Long productId, Long operatorUserId, String productCode,
                                                             String nameCn, String nameEn,
                                                             Map<String, String> promptFields) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        ShowroomProductRevision currentRevision = contentService.requireCurrentProductRevision(productId);
        Map<String, String> nextFields = new LinkedHashMap<>(currentRevision.fields());
        String coverImage = productCoverImageService.generateCoverImage(productCode, nameCn, nameEn, promptFields);
        nextFields.put("cover_image", coverImage);
        ShowroomProductRevision savedDraft = contentService.saveProductDraft(new ShowroomProductDraft(productId,
                snapshot.productCode(), currentRevision.nameCn(), currentRevision.nameEn(), nextFields));
        contentService.publishProductRevision(savedDraft.revisionId(), operatorUserId);
        return coverImage;
    }

    private void generateAndPublishProductCoverImage(Long productId, Long operatorUserId) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        ShowroomProductRevision currentRevision = contentService.requireCurrentProductRevision(productId);
        generateAndPublishSingleProductCoverImage(productId, operatorUserId,
                requireText(snapshot.productCode(), "SHOWROOM_COVER_GENERATION_FAILED: product code is required"),
                requireText(currentRevision.nameCn(), "SHOWROOM_COVER_GENERATION_FAILED: product chinese name is required"),
                requireText(currentRevision.nameEn(), "SHOWROOM_COVER_GENERATION_FAILED: product english name is required"),
                new LinkedHashMap<>(currentRevision.fields()));
    }

    private ShowroomNarrationVersion requireLatestNarrationForAudio(Long productId,
                                                                    ShowroomNarrationLanguage language) {
        ShowroomNarrationKey key = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT, productId,
                ShowroomNarrationAudienceType.PUBLIC, language);
        ShowroomNarrationVersion version = narrationService.latest(key)
                .orElseThrow(() -> new IllegalStateException(
                        "SHOWROOM_TARGET_NOT_FOUND: latest " + language.name() + " narration not found"));
        if (!hasText(version.scriptText())) {
            throw new IllegalStateException(
                    "SHOWROOM_SCRIPT_MISSING: latest " + language.name() + " narration script is required");
        }
        return version;
    }

    private ShowroomNarrationVersion requireLatestNarrationForRevision(Long productId, Long sourceRevisionId,
                                                                       ShowroomNarrationLanguage language) {
        ShowroomNarrationKey key = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT, productId,
                ShowroomNarrationAudienceType.PUBLIC, language);
        ShowroomNarrationVersion version = narrationService.latest(key, sourceRevisionId)
                .orElseThrow(() -> new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: latest "
                        + language.name() + " narration not found for current published product revision"));
        if (!hasText(version.scriptText())) {
            throw new IllegalStateException(
                    "SHOWROOM_SCRIPT_MISSING: latest " + language.name() + " narration script is required");
        }
        return version;
    }

    private ShowroomNarrationVersion ensureCurrentRevisionZhNarration(Long productId,
                                                                      ShowroomProductRevision currentRevision) {
        ShowroomNarrationKey key = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT, productId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH);
        return narrationService.latest(key, currentRevision.revisionId())
                .filter(version -> hasText(version.scriptText()))
                .orElseGet(() -> generateCurrentRevisionZhNarration(productId, currentRevision));
    }

    private ShowroomNarrationVersion ensureCurrentRevisionEnNarration(Long productId,
                                                                      ShowroomProductRevision currentRevision,
                                                                      ShowroomNarrationVersion zhNarration) {
        ShowroomNarrationKey key = new ShowroomNarrationKey(ShowroomNarrationTargetType.PRODUCT, productId,
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.EN);
        return narrationService.latest(key, currentRevision.revisionId())
                .filter(version -> hasText(version.scriptText()))
                .orElseGet(() -> draftCurrentRevisionEnNarration(productId, currentRevision, zhNarration.scriptText()));
    }

    private ShowroomNarrationVersion generateCurrentRevisionZhNarration(Long productId,
                                                                        ShowroomProductRevision currentRevision) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        String generatedScript = productNarrationCodexService.generateScript(snapshot, currentRevision);
        return narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.PRODUCT, productId, currentRevision.revisionId(),
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.ZH, generatedScript, true));
    }

    private ShowroomNarrationVersion draftCurrentRevisionEnNarration(Long productId,
                                                                     ShowroomProductRevision currentRevision,
                                                                     String zhScriptText) {
        String translatedScript = productNarrationCodexService.translateZhToEn(zhScriptText);
        return narrationService.draftScript(new ShowroomNarrationDraftCommand(
                ShowroomNarrationTargetType.PRODUCT, productId, currentRevision.revisionId(),
                ShowroomNarrationAudienceType.PUBLIC, ShowroomNarrationLanguage.EN, translatedScript, true));
    }

    private ShowroomAdminController.ProductBatchGenerateFailureRespVO toBatchFailure(
            ShowroomAdminController.ProductPageRespVO row, RuntimeException exception) {
        return new ShowroomAdminController.ProductBatchGenerateFailureRespVO(row.productId(), row.productCode(),
                nullToEmpty(row.revision().nameCn()), batchFailureReason(exception));
    }

    private static String batchFailureReason(RuntimeException exception) {
        if (exception.getMessage() != null && !exception.getMessage().trim().isEmpty()) {
            return exception.getMessage().trim();
        }
        Throwable cause = exception.getCause();
        if (cause != null && cause.getMessage() != null && !cause.getMessage().trim().isEmpty()) {
            return cause.getMessage().trim();
        }
        return exception.getClass().getSimpleName();
    }

    private void validateCompanyNarrationPublishPair(ShowroomNarrationVersion zhNarration,
                                                     ShowroomNarrationVersion enNarration) {
        if (zhNarration.key().targetType() != ShowroomNarrationTargetType.COMPANY
                || enNarration.key().targetType() != ShowroomNarrationTargetType.COMPANY) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company narration versions are required");
        }
        if (!zhNarration.key().targetId().equals(enNarration.key().targetId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company narration target mismatch");
        }
        if (zhNarration.key().audienceType() != ShowroomNarrationAudienceType.PUBLIC
                || enNarration.key().audienceType() != ShowroomNarrationAudienceType.PUBLIC) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company narration audience mismatch");
        }
        if (zhNarration.key().language() != ShowroomNarrationLanguage.ZH
                || enNarration.key().language() != ShowroomNarrationLanguage.EN) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company narration language mismatch");
        }
        if (zhNarration.audioFileId() == null || enNarration.audioFileId() == null) {
            throw new IllegalStateException("SHOWROOM_AUDIO_GENERATION_FAILED: both company narration audios are required");
        }
    }

    private ShowroomAdminController.CompanyNarrationVersionRespVO toCompanyNarrationVersionResp(
            ShowroomNarrationVersion narration) {
        return new ShowroomAdminController.CompanyNarrationVersionRespVO(narration.id(),
                narration.key().language().name(), narration.scriptText(), narration.audioFileId(),
                narration.audioDurationSeconds(), fileUrl(narration.audioFileId()), nullToEmpty(narration.voice()));
    }

    private List<ShowroomAdminController.NarrationAvailabilityRespVO> narrationAvailabilities(
            ShowroomNarrationTargetType targetType, Long targetId) {
        List<ShowroomAdminController.NarrationAvailabilityRespVO> narrations = new ArrayList<>();
        for (ShowroomNarrationLanguage language : ShowroomNarrationLanguage.values()) {
            narrationService.live(new ShowroomNarrationKey(targetType, targetId,
                            ShowroomNarrationAudienceType.PUBLIC, language))
                    .ifPresent(version -> narrations.add(new ShowroomAdminController.NarrationAvailabilityRespVO(
                            version.id(), version.key().language().name(), version.key().audienceType().name(),
                            version.status().name(), version.live(), version.audioFileId() != null)));
        }
        return List.copyOf(narrations);
    }

    private List<Long> relatedProductIds(Long productRevisionId) {
        return productRevisionRelationMapper.selectListByProductRevisionId(productRevisionId).stream()
                .map(relation -> relation.getRelatedProductId())
                .toList();
    }

    private String resolveProductStatus(Long productId, ShowroomProductRevision revision) {
        var activeAssignment = assignmentService.getLatestOpenWholeProductAssignment(productId);
        if (activeAssignment != null && STATUS_OPEN.equals(activeAssignment.status())) {
            return STATUS_IN_FILLING;
        }
        ShowroomChangeRequestDO changeRequest = latestChangeRequest(TARGET_PRODUCT, productId);
        if (changeRequest != null && revision.revisionId().equals(changeRequest.getTargetRevisionId())) {
            return normalizeApprovalStatus(changeRequest.getStatus());
        }
        return normalizeApprovalStatus(revision.status());
    }

    private ShowroomAdminController.ProductAssignmentRespVO activeProductAssignment(Long productId) {
        var assignment = assignmentService.getLatestOpenWholeProductAssignment(productId);
        if (assignment == null) {
            return null;
        }
        return new ShowroomAdminController.ProductAssignmentRespVO(assignment.assignmentId(),
                assignment.assigneeUserId(), assignment.status());
    }

    private boolean isApprovedProductStatus(String status) {
        return STATUS_APPROVED.equals(status) || STATUS_PUBLISHED.equals(status);
    }

    private ShowroomChangeRequestDO latestChangeRequest(String targetType, Long targetId) {
        List<ShowroomChangeRequestDO> requests = changeRequestMapper.selectListByTarget(targetType, targetId);
        return requests.isEmpty() ? null : requests.get(0);
    }

    private boolean matchesProduct(ShowroomAdminController.ProductPageRespVO row,
                                   ShowroomAdminController.PageQueryReqVO req) {
        ShowroomAdminController.ProductDetailRespVO displayRevision = row.displayRevision();
        if (req.productId() != null && !req.productId().equals(row.productId())) {
            return false;
        }
        String keyword = normalizeKeyword(req.keyword());
        if (hasText(keyword) && !containsIgnoreCase(row.productCode(), keyword)
                && !containsIgnoreCase(displayRevision.nameCn(), keyword)
                && !containsIgnoreCase(displayRevision.nameEn(), keyword)) {
            return false;
        }
        Map<String, String> fields = displayRevision.fields();
        if (hasText(req.ownerCompanyId()) && !req.ownerCompanyId().trim().equals(fields.get("owner_company_id"))) {
            return false;
        }
        if (hasText(req.ownerType()) && !req.ownerType().trim().equalsIgnoreCase(fields.get("product_owner_type"))) {
            return false;
        }
        if (hasText(req.lifecycleStage())
                && !req.lifecycleStage().trim().equalsIgnoreCase(fields.get("lifecycle_stage"))) {
            return false;
        }
        if ("COMPLETE".equalsIgnoreCase(req.incompleteStatus()) && row.incomplete()) {
            return false;
        }
        if ("INCOMPLETE".equalsIgnoreCase(req.incompleteStatus()) && !row.incomplete()) {
            return false;
        }
        return !hasText(req.approvalStatus())
                || req.approvalStatus().trim().equalsIgnoreCase(row.revision().status());
    }

    private ShowroomProductRevision resolveTargetProductRevision(Long productId, Long revisionId,
                                                                 ShowroomProductRevision latestRevision) {
        if (revisionId == null) {
            return latestRevision;
        }
        ShowroomProductRevision targetRevision = contentService.getProductRevision(revisionId);
        if (!productId.equals(targetRevision.productId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: product revision does not belong to product");
        }
        return targetRevision;
    }

    private ShowroomProductRevision resolveDisplayProductRevision(ShowroomProductSnapshot snapshot,
                                                                  ShowroomProductRevision latestRevision) {
        return snapshot.currentRevisionId()
                .map(contentService::getProductRevision)
                .orElse(latestRevision);
    }

    private static boolean matchesHall(ShowroomHall hall, String keyword) {
        String normalizedKeyword = normalizeKeyword(keyword);
        return !hasText(normalizedKeyword)
                || containsIgnoreCase(hall.hallCode(), normalizedKeyword)
                || containsIgnoreCase(hall.name(), normalizedKeyword)
                || containsIgnoreCase(hall.description(), normalizedKeyword);
    }

    private ShowroomDisplayController.CompanySummary companySummary(ShowroomCompanyRevision company) {
        ShowroomCompanySnapshot snapshot = contentService.getCompany(company.companyId());
        return new ShowroomDisplayController.CompanySummary(company.companyId(), snapshot.displayName(),
                firstNonBlank(company.fields().get("park_introduction"), company.fields().get("development_history")));
    }

    private ShowroomDisplayController.DisplayCard productCard(Long productId) {
        ShowroomProductSnapshot snapshot = contentService.getProduct(productId);
        try {
            ShowroomProductRevision revision = contentService.getCurrentOrLatestProductRevision(productId);
            String previewImageUrl = firstNonBlank(previewImageUrl(TARGET_PRODUCT, productId),
                    revision.fields().get("cover_image"));
            String nameCn = hasText(revision.nameCn()) ? revision.nameCn() : snapshot.productCode();
            return new ShowroomDisplayController.DisplayCard(productId, nameCn, nullToEmpty(revision.nameEn()),
                    revision.incomplete(), previewImageUrl);
        } catch (IllegalStateException ex) {
            String previewImageUrl = previewImageUrl(TARGET_PRODUCT, productId);
            return new ShowroomDisplayController.DisplayCard(productId, snapshot.productCode(), "",
                    snapshot.incomplete(), previewImageUrl);
        }
    }

    private List<ShowroomDisplayController.PublicField> companyFields(Map<String, String> fields) {
        List<ShowroomDisplayController.PublicField> publicFields = new ArrayList<>();
        for (String fieldCode : COMPANY_FIELD_ORDER) {
            String value = fields.get(fieldCode);
            if (hasText(value)) {
                publicFields.add(new ShowroomDisplayController.PublicField(companyFieldLabel(fieldCode), value));
            }
        }
        return List.copyOf(publicFields);
    }

    private List<ShowroomDisplayController.PublicField> productFields(ShowroomProductRevision revision) {
        List<ShowroomDisplayController.PublicField> fields = new ArrayList<>();
        if (hasText(revision.nameCn())) {
            fields.add(new ShowroomDisplayController.PublicField(productFieldLabel("name_cn"), revision.nameCn()));
        }
        if (hasText(revision.nameEn())) {
            fields.add(new ShowroomDisplayController.PublicField(productFieldLabel("name_en"), revision.nameEn()));
        }
        for (String fieldCode : PRODUCT_FIELD_ORDER) {
            String value = revision.fields().get(fieldCode);
            if (hasText(value) && ShowroomFieldCatalog.productField(fieldCode).tier() == ShowroomFieldTierEnum.BASIC) {
                fields.add(new ShowroomDisplayController.PublicField(productFieldLabel(fieldCode),
                        formatProductFieldValue(fieldCode, value)));
            }
        }
        return List.copyOf(fields);
    }

    private ShowroomDisplayController.NarrationSummary narrationSummary(String targetType, Long targetId) {
        return new ShowroomDisplayController.NarrationSummary(targetType, targetId);
    }

    private AppConfigNarrationPair requireLiveNarrationPair(ShowroomNarrationTargetType targetType, Long targetId,
                                                            Long sourceRevisionId, String targetLabel) {
        return new AppConfigNarrationPair(
                requireLiveNarration(targetType, targetId, sourceRevisionId, ShowroomNarrationLanguage.ZH, targetLabel),
                requireLiveNarration(targetType, targetId, sourceRevisionId, ShowroomNarrationLanguage.EN, targetLabel));
    }

    private ShowroomNarrationVersion requireLiveNarration(ShowroomNarrationTargetType targetType, Long targetId,
                                                          Long sourceRevisionId, ShowroomNarrationLanguage language,
                                                          String targetLabel) {
        ShowroomNarrationVersion version = narrationService.live(new ShowroomNarrationKey(targetType, targetId,
                        ShowroomNarrationAudienceType.PUBLIC, language))
                .orElseThrow(() -> new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: live "
                        + targetLabel + " " + language.name() + " narration not found"));
        if (!sourceRevisionId.equals(version.sourceRevisionId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: live " + targetLabel + " "
                    + language.name() + " narration source revision mismatch");
        }
        requireText(version.scriptText(), "SHOWROOM_SCRIPT_MISSING: live " + targetLabel + " "
                + language.name() + " narration text is required");
        if (version.audioFileId() == null) {
            throw new IllegalStateException("SHOWROOM_AUDIO_GENERATION_FAILED: live " + targetLabel + " "
                    + language.name() + " narration audio is required");
        }
        return version;
    }

    private String requirePreviewImageUrl(String targetType, Long targetId, Long sourceRevisionId, String targetLabel) {
        ShowroomPreviewAssetVersionDO version = previewAssetVersionMapper.selectLatestPublishedByKey(targetType, targetId);
        if (version == null || version.getImageFileId() == null) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: live " + targetLabel
                    + " preview asset is required");
        }
        if (sourceRevisionId != null && !sourceRevisionId.equals(version.getSourceRevisionId())) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: live " + targetLabel
                    + " preview asset source revision mismatch");
        }
        return fileUrl(version.getImageFileId());
    }

    private String previewImageUrl(String targetType, Long targetId) {
        ShowroomPreviewAssetVersionDO version = previewAssetVersionMapper.selectLatestPublishedByKey(targetType,
                targetId);
        Long imageFileId = version == null ? null : version.getImageFileId();
        return imageFileId == null ? "" : fileUrl(imageFileId);
    }

    private String fileUrl(Long fileId) {
        FileDO file = fileMapper.selectById(fileId);
        if (file == null) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: file not found: " + fileId);
        }
        return "/admin-api/infra/file/" + file.getConfigId() + "/get/" + file.getPath();
    }

    private static String fieldLabel(String targetType, String fieldCode) {
        return ShowroomFieldDisplaySupport.fieldLabel(targetType, fieldCode);
    }

    private static String companyFieldLabel(String fieldCode) {
        return ShowroomFieldDisplaySupport.fieldLabel(TARGET_COMPANY, fieldCode);
    }

    private static String productFieldLabel(String fieldCode) {
        return ShowroomFieldDisplaySupport.fieldLabel(TARGET_PRODUCT, fieldCode);
    }

    private String formatProductFieldValue(String fieldCode, String rawValue) {
        return ShowroomFieldDisplaySupport.formatStoredFieldValue(
                TARGET_PRODUCT, fieldCode, rawValue, contentService);
    }

    private static String normalizeApprovalStatus(String status) {
        if (STATUS_PENDING_SUPERVISOR_REVIEW.equals(status)) {
            return STATUS_PENDING_SUPERVISOR_APPROVAL;
        }
        return status;
    }

    private record AppConfigNarrationPair(ShowroomNarrationVersion zh, ShowroomNarrationVersion en) {
    }

    private static <T> List<T> page(List<T> values, Integer pageNo, Integer pageSize) {
        int resolvedPageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int resolvedPageSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 20);
        int fromIndex = Math.min((resolvedPageNo - 1) * resolvedPageSize, values.size());
        int toIndex = Math.min(fromIndex + resolvedPageSize, values.size());
        return values.subList(fromIndex, toIndex);
    }

    private static <T> PageResult<T> pageResult(List<T> values, Integer pageNo, Integer pageSize) {
        return new PageResult<>(page(values, pageNo, pageSize), (long) values.size());
    }

    private static Map<String, String> requireMap(Map<String, String> value, String message) {
        if (value == null) {
            throw new IllegalStateException(message);
        }
        return Map.copyOf(value);
    }

    private static Long requireId(Long value, String message) {
        if (value == null || value <= 0L) {
            throw new IllegalStateException(message);
        }
        return value;
    }

    private static int requirePositiveInt(Integer value, String message) {
        if (value == null || value <= 0) {
            throw new IllegalStateException(message);
        }
        return value;
    }

    private static <T> List<T> requireList(List<T> value, String message) {
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(message);
        }
        return List.copyOf(value);
    }

    private static String requireText(String value, String message) {
        if (!hasText(value)) {
            throw new IllegalStateException(message);
        }
        return value.trim();
    }

    private static String normalizeKeyword(String keyword) {
        return keyword == null ? "" : keyword.trim();
    }

    private static boolean containsIgnoreCase(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword.toLowerCase());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String firstNonBlank(String firstValue, String secondValue) {
        if (hasText(firstValue)) {
            return firstValue;
        }
        return nullToEmpty(secondValue);
    }
}
