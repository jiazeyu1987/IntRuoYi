package cn.iocoder.yudao.module.showroom.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyRevision;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCommentAnchorType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHall;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductComment;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentDetail;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentSubmitResult;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomApprovalDetail;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentCreate;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomFieldAssignment;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomVersionAudit;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomAssignmentService;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/showroom")
@Validated
public class ShowroomAdminController {

    private final ShowroomApiRuntime runtime;
    private final ShowroomWorkflowFacade workflowFacade;
    private final ShowroomAssignmentService assignmentService;
    private final ShowroomProductCommentService commentService;

    @Autowired
    public ShowroomAdminController(ShowroomApiRuntime runtime, ShowroomWorkflowFacade workflowFacade,
                                   ShowroomAssignmentService assignmentService,
                                   ShowroomProductCommentService commentService) {
        this.runtime = runtime;
        this.workflowFacade = workflowFacade;
        this.assignmentService = assignmentService;
        this.commentService = commentService;
    }

    @GetMapping("/company/current")
    public CommonResult<CompanyCurrentRespVO> getCompanyCurrent() {
        return success(runtime.getCompanyCurrent());
    }

    @PutMapping("/company/draft")
    public CommonResult<ShowroomCompanyRevision> saveCompanyDraft(@RequestBody CompanyDraftReqVO reqVO) {
        return success(runtime.saveCompanyDraft(reqVO));
    }

    @PostMapping("/company/submit")
    public CommonResult<ShowroomChangeRequest> submitCompany(@RequestBody SubmitReqVO reqVO) {
        return success(workflowFacade.submit("COMPANY", reqVO.targetId(), reqVO.targetRevisionId(),
                reqVO.fieldCodes(), reqVO.moduleCode(), reqVO.submittedBy(), reqVO.submitterDeptId(),
                reqVO.supervisorUserId(), reqVO.gaoxinUserId()));
    }

    @GetMapping("/company/history")
    public CommonResult<List<VersionHistoryRespVO>> getCompanyHistory(@RequestParam("id") Long id) {
        return success(runtime.versionHistory("COMPANY", id));
    }

    @GetMapping("/product/page")
    public CommonResult<List<ProductPageRespVO>> getProductPage(PageQueryReqVO reqVO) {
        return success(runtime.listProducts(reqVO));
    }

    @PostMapping("/product/create")
    public CommonResult<ShowroomProductRevision> createProduct(@RequestBody ProductDraftReqVO reqVO) {
        return success(runtime.saveProductDraft(reqVO));
    }

    @GetMapping("/product/get")
    public CommonResult<ProductDetailRespVO> getProduct(@RequestParam("id") Long id) {
        return success(runtime.getProductDetail(id));
    }

    @PutMapping("/product/draft")
    public CommonResult<ShowroomProductRevision> saveProductDraft(@RequestBody ProductDraftReqVO reqVO) {
        return success(runtime.saveProductDraft(reqVO));
    }

    @DeleteMapping("/product/delete")
    public CommonResult<Boolean> deleteProduct(@RequestParam("id") Long id) {
        runtime.deleteProduct(id);
        return success(true);
    }

    @PostMapping("/product/submit")
    public CommonResult<ShowroomChangeRequest> submitProduct(@RequestBody SubmitReqVO reqVO) {
        return success(workflowFacade.submit("PRODUCT", reqVO.targetId(), reqVO.targetRevisionId(),
                reqVO.fieldCodes(), reqVO.moduleCode(), reqVO.submittedBy(), reqVO.submitterDeptId(),
                reqVO.supervisorUserId(), reqVO.gaoxinUserId()));
    }

    @GetMapping("/product/history")
    public CommonResult<List<VersionHistoryRespVO>> getProductHistory(@RequestParam("id") Long id) {
        return success(runtime.versionHistory("PRODUCT", id));
    }

    @GetMapping("/hall/page")
    public CommonResult<List<HallPageRespVO>> getHallPage(PageQueryReqVO reqVO) {
        return success(runtime.listHalls(reqVO));
    }

    @PostMapping("/hall/create")
    public CommonResult<ShowroomHall> createHall(@RequestBody HallSaveReqVO reqVO) {
        return success(runtime.createHall(reqVO));
    }

    @PutMapping("/hall/update")
    public CommonResult<ShowroomHall> updateHall(@RequestBody HallUpdateReqVO reqVO) {
        return success(runtime.updateHall(reqVO));
    }

    @DeleteMapping("/hall/delete")
    public CommonResult<Boolean> deleteHall(@RequestParam("id") Long id) {
        runtime.deleteHall(id);
        return success(true);
    }

    @PutMapping("/hall/update-product-mapping")
    public CommonResult<ShowroomHall> updateHallProductMapping(@RequestBody HallMappingReqVO reqVO) {
        return success(runtime.updateHallProductMapping(reqVO));
    }

    @GetMapping("/approval/page")
    public CommonResult<List<ShowroomChangeRequest>> getApprovalPage() {
        return success(workflowFacade.listApprovals());
    }

    @GetMapping("/approval/get")
    public CommonResult<ShowroomApprovalDetail> getApproval(@RequestParam("id") Long id) {
        return success(workflowFacade.getApproval(id));
    }

    @PostMapping("/approval/supervisor-approve")
    public CommonResult<ShowroomChangeRequest> supervisorApprove(@RequestBody ApprovalActionReqVO reqVO) {
        return success(workflowFacade.supervisorApprove(reqVO.id(), reqVO.reviewerUserId()));
    }

    @PostMapping("/approval/supervisor-reject")
    public CommonResult<ShowroomChangeRequest> supervisorReject(@RequestBody ApprovalRejectReqVO reqVO) {
        return success(workflowFacade.supervisorReject(reqVO.id(), reqVO.reviewerUserId(), reqVO.reason()));
    }

    @PostMapping("/approval/gaoxin-approve")
    public CommonResult<ShowroomChangeRequest> gaoxinApprove(@RequestBody ApprovalActionReqVO reqVO) {
        return success(workflowFacade.gaoxinApproveAndPublish(reqVO.id(), reqVO.reviewerUserId()));
    }

    @PostMapping("/approval/gaoxin-reject")
    public CommonResult<ShowroomChangeRequest> gaoxinReject(@RequestBody ApprovalRejectReqVO reqVO) {
        return success(workflowFacade.gaoxinReject(reqVO.id(), reqVO.reviewerUserId(), reqVO.reason()));
    }

    @PostMapping("/assignment/create")
    public CommonResult<ShowroomFieldAssignment> createAssignment(@RequestBody AssignmentCreateReqVO reqVO) {
        return success(assignmentService.createAssignment(new ShowroomAssignmentCreate(reqVO.targetType(),
                reqVO.targetId(), reqVO.fieldCode(), reqVO.assigneeUserId(), reqVO.assignedBy(), null)));
    }

    @GetMapping("/assignment/get")
    public CommonResult<ShowroomAssignmentDetail> getAssignment(@RequestParam("id") Long id) {
        return success(assignmentService.getAssignment(id));
    }

    @GetMapping("/assignment/page")
    public CommonResult<List<ShowroomAssignmentDetail>> getAssignmentPage(AssignmentPageReqVO reqVO) {
        return success(assignmentService.pageAssignments(reqVO.targetType(), reqVO.targetId(),
                reqVO.assigneeUserId(), reqVO.status(), reqVO.pageNo(), reqVO.pageSize()));
    }

    @PostMapping("/assignment/complete-and-submit")
    public CommonResult<ShowroomAssignmentSubmitResult> completeAndSubmitAssignment(
            @RequestBody AssignmentCompleteReqVO reqVO) {
        return success(assignmentService.completeAndSubmit(reqVO.assignmentId(), reqVO.fieldValue(),
                reqVO.operatorUserId(), reqVO.gaoxinUserId()));
    }

    @PostMapping("/product-comment/create")
    public CommonResult<ShowroomProductComment> createProductComment(@RequestBody ProductCommentCreateReqVO reqVO) {
        return success(commentService.createThread(reqVO.productId(), reqVO.targetRevisionId(), reqVO.changeRequestId(),
                ShowroomCommentAnchorType.valueOf(reqVO.anchorType()), reqVO.anchorKey(), reqVO.createdBy(),
                reqVO.content()));
    }

    @GetMapping("/product-comment/page")
    public CommonResult<List<ShowroomProductComment>> getProductCommentPage(ProductCommentPageReqVO reqVO) {
        ShowroomCommentAnchorType anchorType = reqVO.anchorType() == null ? null
                : ShowroomCommentAnchorType.valueOf(reqVO.anchorType());
        return success(commentService.pageByProduct(reqVO.productId(), anchorType, reqVO.anchorKey(),
                reqVO.changeRequestId(), reqVO.status()));
    }

    @PostMapping("/product-comment/reply")
    public CommonResult<ShowroomProductComment> replyProductComment(@RequestBody ProductCommentReplyReqVO reqVO) {
        return success(commentService.reply(reqVO.commentId(), reqVO.createdBy(), reqVO.content()));
    }

    @PostMapping("/product-comment/resolve")
    public CommonResult<ShowroomProductComment> resolveProductComment(@RequestBody ProductCommentResolveReqVO reqVO) {
        return success(commentService.resolve(reqVO.commentId(), reqVO.resolvedBy()));
    }

    @PostMapping("/narration/generate-script")
    public CommonResult<ShowroomNarrationVersion> generateNarrationScript(@RequestBody NarrationDraftReqVO reqVO) {
        return success(runtime.saveNarrationDraft(reqVO));
    }

    @GetMapping("/narration/get")
    public CommonResult<ShowroomNarrationVersion> getNarration(@RequestParam("targetType") String targetType,
                                                               @RequestParam("targetId") Long targetId,
                                                               @RequestParam("audienceType") String audienceType,
                                                               @RequestParam("language") String language) {
        return success(runtime.getNarration(targetType, targetId, audienceType, language));
    }

    @PostMapping("/narration/generate-audio")
    public CommonResult<ShowroomNarrationVersion> generateNarrationAudio(@RequestBody NarrationAudioGenerateReqVO reqVO) {
        return success(runtime.generateNarrationAudio(reqVO));
    }

    @PutMapping("/narration/draft")
    public CommonResult<ShowroomNarrationVersion> saveNarrationDraft(@RequestBody NarrationDraftReqVO reqVO) {
        return success(runtime.saveNarrationDraft(reqVO));
    }

    @PostMapping("/narration/submit")
    public CommonResult<ShowroomNarrationVersion> submitNarration(@RequestBody NarrationSubmitReqVO reqVO) {
        return success(runtime.submitNarration(reqVO));
    }

    public record CompanyDraftReqVO(Long companyId, String companyType, String displayName,
                                    Map<String, String> fields) {
    }

    public record CompanyCurrentRespVO(Long companyId, Long revisionId, int revisionNo, String status,
                                       Map<String, String> fields, String companyType, String displayName,
                                       boolean live) {
    }

    public record PageQueryReqVO(String keyword, Integer pageNo, Integer pageSize, String ownerCompanyId,
                                 String ownerType, String lifecycleStage, String incompleteStatus,
                                 String approvalStatus) {

        public PageQueryReqVO(String keyword, Integer pageNo, Integer pageSize) {
            this(keyword, pageNo, pageSize, null, null, null, null, null);
        }
    }

    public record ProductDraftReqVO(Long productId, String productCode, String nameCn, String nameEn,
                                    Map<String, String> fields) {
    }

    public record SubmitReqVO(Long targetId, Long targetRevisionId, List<String> fieldCodes, String moduleCode,
                              Long submittedBy, Long submitterDeptId, Long supervisorUserId, Long gaoxinUserId) {
    }

    public record HallSaveReqVO(String hallCode, String name, String description) {
    }

    public record HallUpdateReqVO(Long hallId, String name, String description) {
    }

    public record HallMappingReqVO(Long hallId, List<HallProductMappingReqVO> products) {
    }

    public record HallProductMappingReqVO(Long productId, Integer displayOrder) {
    }

    public record ApprovalActionReqVO(Long id, Long reviewerUserId) {
    }

    public record ApprovalRejectReqVO(Long id, Long reviewerUserId, String reason) {
    }

    public record AssignmentCreateReqVO(String targetType, Long targetId, String fieldCode, Long assigneeUserId,
                                        Long assignedBy) {
    }

    public record AssignmentPageReqVO(String targetType, Long targetId, Long assigneeUserId, String status,
                                      Integer pageNo, Integer pageSize) {
    }

    public record AssignmentCompleteReqVO(Long assignmentId, String fieldValue, Long operatorUserId,
                                          Long gaoxinUserId) {
    }

    public record DiscussionSummaryRespVO(int totalComments, int openComments, int resolvedComments) {
    }

    public record NarrationAvailabilityRespVO(Long narrationVersionId, String language, String audienceType,
                                              String status, boolean live, boolean audioReady) {
    }

    public record LatestNarrationRespVO(Long narrationVersionId, String language, String audienceType,
                                        String status, boolean live, boolean audioReady, String audioUrl,
                                        String voice) {
    }

    public record ProductDetailRespVO(Long productId, String productCode, Long currentRevisionId, boolean incomplete,
                                      boolean live, Long revisionId, int revisionNo, String status, String nameCn,
                                      String nameEn, Map<String, String> fields, List<Long> relatedProductIds,
                                      DiscussionSummaryRespVO discussionSummary,
                                      List<NarrationAvailabilityRespVO> narrations) {
    }

    public record ProductPageRespVO(Long productId, String productCode, Long currentRevisionId, boolean incomplete,
                                    boolean live, ProductDetailRespVO revision,
                                    LatestNarrationRespVO latestNarration) {
    }

    public record HallPageRespVO(Long hallId, String hallCode, String name, String description,
                                 List<HallProductMappingReqVO> productMappings, int productCount) {
    }

    public record VersionDiffItemRespVO(String fieldCode, String label, String oldValue, String newValue,
                                        Long operatorId, String operatorAction, Instant createdAt) {
    }

    public record VersionHistoryRespVO(Long revisionId, Integer revisionNo, String status,
                                       List<VersionDiffItemRespVO> diffItems) {
    }

    public record ProductCommentCreateReqVO(Long productId, Long targetRevisionId, Long changeRequestId,
                                            String anchorType, String anchorKey, Long createdBy, String content) {
    }

    public record ProductCommentPageReqVO(Long productId, String anchorType, String anchorKey, Long changeRequestId,
                                          String status) {
    }

    public record ProductCommentReplyReqVO(Long commentId, Long createdBy, String content) {
    }

    public record ProductCommentResolveReqVO(Long commentId, Long resolvedBy) {
    }

    public record NarrationDraftReqVO(String targetType, Long targetId, Long sourceRevisionId, String audienceType,
                                      String language, String scriptText, Long audioFileId,
                                      Integer audioDurationSeconds, boolean generatedByAi) {
    }

    public record NarrationAudioGenerateReqVO(Long narrationVersionId) {
    }

    public record NarrationSubmitReqVO(Long narrationVersionId, Long supervisorUserId, Long gaoxinUserId) {
    }

}
