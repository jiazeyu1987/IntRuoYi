package cn.iocoder.yudao.module.showroom.integration;

import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import cn.iocoder.yudao.module.showroom.controller.admin.ShowroomAdminController;
import cn.iocoder.yudao.module.showroom.controller.display.ShowroomDisplayController;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomHttpApiIntegrationTest {

    @Test
    void controllersShouldExposeRealAdminAndDisplayRoutes() {
        assertTrue(ShowroomAdminController.class.isAnnotationPresent(RestController.class));
        assertTrue(ShowroomDisplayController.class.isAnnotationPresent(RestController.class));
        assertEquals("/showroom", ShowroomAdminController.class.getAnnotation(RequestMapping.class).value()[0]);
        assertEquals("/showroom/display",
                ShowroomDisplayController.class.getAnnotation(RequestMapping.class).value()[0]);
    }

    @Test
    void adminCurrentShouldExposeScaffoldOrLatestDraftBeforeAnyPublish() {
        ShowroomAdminController admin = new ShowroomAdminController(new ShowroomApiRuntime());

        var emptyWorkspace = admin.getCompanyCurrent().getCheckedData();
        assertEquals(0L, emptyWorkspace.companyId());
        assertEquals(null, emptyWorkspace.revisionId());
        assertEquals(0, emptyWorkspace.revisionNo());
        assertEquals("DRAFT", emptyWorkspace.status());
        assertTrue(emptyWorkspace.fields().isEmpty());

        var draft = admin.saveCompanyDraft(new ShowroomAdminController.CompanyDraftReqVO(
                null, "MAIN", "瑛泰展厅", Map.of("development_history", "草稿发展史"))).getCheckedData();
        var latestDraftWorkspace = admin.getCompanyCurrent().getCheckedData();
        assertEquals(draft.companyId(), latestDraftWorkspace.companyId());
        assertEquals(draft.revisionId(), latestDraftWorkspace.revisionId());
        assertEquals(draft.revisionNo(), latestDraftWorkspace.revisionNo());
        assertEquals("DRAFT", latestDraftWorkspace.status());
        assertEquals("草稿发展史", latestDraftWorkspace.fields().get("development_history"));
    }

    @Test
    void adminProductAndHallCrudShouldExposeSearchDeleteAndMaximumPageSize() {
        ShowroomAdminController admin = new ShowroomAdminController(new ShowroomApiRuntime());

        for (int index = 1; index <= 25; index++) {
            admin.createProduct(new ShowroomAdminController.ProductDraftReqVO(
                    null, "P-" + index, "产品" + index, "Product " + index,
                    Map.of("product_owner_type", "YINGTAI", "lifecycle_stage", "REGISTERED")));
            admin.createHall(new ShowroomAdminController.HallSaveReqVO(
                    "H-" + index, "展厅" + index, "描述" + index));
        }

        assertEquals(20, admin.getProductPage(new ShowroomAdminController.PageQueryReqVO(
                "", 1, 99)).getCheckedData().size());
        assertEquals(7, admin.getProductPage(new ShowroomAdminController.PageQueryReqVO(
                "P-2", 1, 20)).getCheckedData().size());
        Long productId = admin.getProductPage(new ShowroomAdminController.PageQueryReqVO(
                "P-25", 1, 20)).getCheckedData().get(0).productId();
        assertTrue(admin.deleteProduct(productId).getCheckedData());
        assertTrue(admin.getProductPage(new ShowroomAdminController.PageQueryReqVO(
                "P-25", 1, 20)).getCheckedData().isEmpty());

        assertEquals(20, admin.getHallPage(new ShowroomAdminController.PageQueryReqVO(
                "", 1, 99)).getCheckedData().size());
        assertEquals(7, admin.getHallPage(new ShowroomAdminController.PageQueryReqVO(
                "H-2", 1, 20)).getCheckedData().size());
        Long hallId = admin.getHallPage(new ShowroomAdminController.PageQueryReqVO(
                "H-25", 1, 20)).getCheckedData().get(0).hallId();
        assertTrue(admin.deleteHall(hallId).getCheckedData());
        assertTrue(admin.getHallPage(new ShowroomAdminController.PageQueryReqVO(
                "H-25", 1, 20)).getCheckedData().isEmpty());
    }

    @Test
    void adminApprovalPublishShouldFeedFrontstageLiveDisplayPayloads() {
        ShowroomApiRuntime runtime = new ShowroomApiRuntime();
        ShowroomAdminController admin = new ShowroomAdminController(runtime);
        ShowroomDisplayController display = new ShowroomDisplayController(runtime);

        ShowroomAdminController.CompanyDraftReqVO companyDraft = new ShowroomAdminController.CompanyDraftReqVO(
                null, "MAIN", "瑛泰展厅", Map.of("development_history", "已批准公司发展史"));
        var companyRevision = admin.saveCompanyDraft(companyDraft).getCheckedData();
        var companyRequest = admin.submitCompany(new ShowroomAdminController.SubmitReqVO(
                companyRevision.companyId(), companyRevision.revisionId(), List.of("development_history"),
                "company", 10L, 20L, 30L, 40L)).getCheckedData();
        admin.supervisorApprove(new ShowroomAdminController.ApprovalActionReqVO(
                companyRequest.changeRequestId(), 30L));
        admin.gaoxinApprove(new ShowroomAdminController.ApprovalActionReqVO(
                companyRequest.changeRequestId(), 40L));

        ShowroomAdminController.ProductDraftReqVO productDraft = new ShowroomAdminController.ProductDraftReqVO(
                null, "YT-GW-001", "导管鞘组", "Introducer Sheath Set",
                Map.of("target_market", "大众展示", "registration_certificate", "进阶注册证"));
        var productRevision = admin.saveProductDraft(productDraft).getCheckedData();
        var productRequest = admin.submitProduct(new ShowroomAdminController.SubmitReqVO(
                productRevision.productId(), productRevision.revisionId(), List.of("target_market"),
                "product", 10L, 20L, 30L, 40L)).getCheckedData();
        admin.supervisorApprove(new ShowroomAdminController.ApprovalActionReqVO(
                productRequest.changeRequestId(), 30L));
        admin.gaoxinApprove(new ShowroomAdminController.ApprovalActionReqVO(
                productRequest.changeRequestId(), 40L));

        var hall = admin.createHall(new ShowroomAdminController.HallSaveReqVO(
                "cardiology", "心内介入类", "心内介入产品展厅")).getCheckedData();
        admin.updateHallProductMapping(new ShowroomAdminController.HallMappingReqVO(
                hall.hallId(), List.of(new ShowroomAdminController.HallProductMappingReqVO(
                productRevision.productId(), 1))));

        var narration = admin.saveNarrationDraft(new ShowroomAdminController.NarrationDraftReqVO(
                "PRODUCT", productRevision.productId(), productRevision.revisionId(), "PUBLIC", "ZH",
                "导管鞘组中文讲解", 9001L, 60, true)).getCheckedData();
        admin.submitNarration(new ShowroomAdminController.NarrationSubmitReqVO(narration.id(), 30L, 40L));

        var home = display.getHome().getCheckedData();
        assertEquals("瑛泰展厅", home.companySummary().displayName());
        assertEquals(1, home.hallEntries().size());

        var hallPayload = display.getHall(hall.hallId()).getCheckedData();
        assertEquals("心内介入类", hallPayload.hall().nameCn());
        assertEquals("导管鞘组", hallPayload.productCards().get(0).nameCn());
        assertFalse(hallPayload.productCards().get(0).incompleteFlag());

        var productPayload = display.getProduct(productRevision.productId()).getCheckedData();
        assertEquals("导管鞘组", productPayload.productCard().nameCn());
        assertTrue(productPayload.publicProductFields().stream()
                .noneMatch(field -> field.label().contains("注册证") || field.label().contains("FIM")));

        var narrationPayload = display.getNarration("PRODUCT", productRevision.productId(), "PUBLIC", "ZH")
                .getCheckedData();
        assertEquals("导管鞘组中文讲解", narrationPayload.text());
        assertTrue(narrationPayload.audioUrl().contains("9001"));
    }

    @Test
    void displayShouldFailFastWhenLiveCompanyIsMissing() {
        ShowroomDisplayController display = new ShowroomDisplayController(new ShowroomApiRuntime());
        assertThrows(IllegalStateException.class, display::getCompany);
    }

}
