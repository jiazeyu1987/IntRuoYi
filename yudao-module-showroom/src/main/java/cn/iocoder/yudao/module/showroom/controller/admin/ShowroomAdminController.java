package cn.iocoder.yudao.module.showroom.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyRevision;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHall;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductComment;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductSnapshot;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.narration.ShowroomNarrationVersion;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomVersionAudit;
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

import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/showroom")
@Validated
public class ShowroomAdminController {

    private final ShowroomApiRuntime runtime;

    public ShowroomAdminController() {
        this(ShowroomApiRuntime.shared());
    }

    @Autowired
    public ShowroomAdminController(ShowroomApiRuntime runtime) {
        this.runtime = runtime;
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
        return success(runtime.submit("COMPANY", reqVO));
    }

    @GetMapping("/company/history")
    public CommonResult<List<ShowroomVersionAudit>> getCompanyHistory(@RequestParam("id") Long id) {
        return success(runtime.versionAudits("COMPANY", id));
    }

    @GetMapping("/product/page")
    public CommonResult<List<ShowroomProductSnapshot>> getProductPage(PageQueryReqVO reqVO) {
        return success(runtime.listProducts(reqVO));
    }

    @PostMapping("/product/create")
    public CommonResult<ShowroomProductRevision> createProduct(@RequestBody ProductDraftReqVO reqVO) {
        return success(runtime.saveProductDraft(reqVO));
    }

    @GetMapping("/product/get")
    public CommonResult<ShowroomProductRevision> getProduct(@RequestParam("id") Long id) {
        return success(runtime.getProductRevision(id));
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
        return success(runtime.submit("PRODUCT", reqVO));
    }

    @GetMapping("/product/history")
    public CommonResult<List<ShowroomVersionAudit>> getProductHistory(@RequestParam("id") Long id) {
        return success(runtime.versionAudits("PRODUCT", id));
    }

    @GetMapping("/hall/page")
    public CommonResult<List<ShowroomHall>> getHallPage(PageQueryReqVO reqVO) {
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
        return success(runtime.listChangeRequests());
    }

    @GetMapping("/approval/get")
    public CommonResult<ShowroomChangeRequest> getApproval(@RequestParam("id") Long id) {
        return success(runtime.getChangeRequest(id));
    }

    @PostMapping("/approval/supervisor-approve")
    public CommonResult<ShowroomChangeRequest> supervisorApprove(@RequestBody ApprovalActionReqVO reqVO) {
        return success(runtime.supervisorApprove(reqVO));
    }

    @PostMapping("/approval/gaoxin-approve")
    public CommonResult<ShowroomChangeRequest> gaoxinApprove(@RequestBody ApprovalActionReqVO reqVO) {
        return success(runtime.gaoxinApproveAndPublish(reqVO));
    }

    @PostMapping("/product-comment/create")
    public CommonResult<ShowroomProductComment> createProductComment(@RequestBody ProductCommentCreateReqVO reqVO) {
        return success(runtime.createComment(reqVO));
    }

    @GetMapping("/product-comment/page")
    public CommonResult<List<ShowroomProductComment>> getProductCommentPage(ProductCommentPageReqVO reqVO) {
        return success(runtime.pageComments(reqVO));
    }

    @PostMapping("/narration/generate-script")
    public CommonResult<ShowroomNarrationVersion> generateNarrationScript(@RequestBody NarrationDraftReqVO reqVO) {
        return success(runtime.saveNarrationDraft(reqVO));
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
                                       Map<String, String> fields) {
    }

    public record PageQueryReqVO(String keyword, Integer pageNo, Integer pageSize) {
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

    public record ProductCommentCreateReqVO(Long productId, Long targetRevisionId, Long changeRequestId,
                                            String anchorType, String anchorKey, Long createdBy, String content) {
    }

    public record ProductCommentPageReqVO(Long productId, String anchorType, String anchorKey, Long changeRequestId) {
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
