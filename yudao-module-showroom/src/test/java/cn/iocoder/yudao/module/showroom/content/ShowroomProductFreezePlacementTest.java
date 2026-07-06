package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallItemMapping;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallProductMapping;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductFreezeResult;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomContentService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomProductFreezePlacementTest {

    private final ShowroomContentService contentService = new ShowroomContentService();

    @Test
    void freezeShouldExtractProductFromAllHallsAndUnfreezeShouldRestoreLayouts() {
        Long frozenProductId = createProduct("freeze-p-1");
        Long retainedProductId = createProduct("freeze-p-2");
        Long firstHallId = contentService.createHall("freeze-hall-1", "冻结展柜1", "Freeze Hall 1", "", "")
                .hallId();
        Long secondHallId = contentService.createHall("freeze-hall-2", "冻结展柜2", "Freeze Hall 2", "", "")
                .hallId();

        contentService.replaceHallCanvasLayout(firstHallId, List.of(
                new ShowroomHallProductMapping(frozenProductId, 1,
                        bd("0.000000"), bd("0.000000"), bd("1.000000"), bd("1.000000"))));
        contentService.replaceHallCanvasLayout(secondHallId, List.of(
                new ShowroomHallProductMapping(retainedProductId, 1,
                        bd("0.000000"), bd("0.000000"), bd("1.000000"), bd("0.500000")),
                new ShowroomHallProductMapping(frozenProductId, 2,
                        bd("0.000000"), bd("0.500000"), bd("1.000000"), bd("0.500000"))));

        ShowroomProductFreezeResult freezeResult = contentService.freezeProduct(frozenProductId, 901L);

        assertEquals(frozenProductId, freezeResult.productId());
        assertTrue(freezeResult.frozen());
        assertEquals(List.of(firstHallId, secondHallId), freezeResult.affectedHallIds());
        assertTrue(contentService.getProduct(frozenProductId).frozen());
        assertTrue(contentService.getHall(firstHallId).itemMappings().isEmpty());
        assertEquals(List.of(retainedProductId), contentService.getHall(secondHallId).productMappings().stream()
                .map(ShowroomHallProductMapping::productId)
                .toList());

        ShowroomProductFreezeResult unfreezeResult = contentService.unfreezeProduct(frozenProductId, 902L);

        assertEquals(frozenProductId, unfreezeResult.productId());
        assertFalse(unfreezeResult.frozen());
        assertEquals(List.of(firstHallId, secondHallId), unfreezeResult.affectedHallIds());
        assertFalse(contentService.getProduct(frozenProductId).frozen());
        assertEquals(List.of(frozenProductId), contentService.getHall(firstHallId).productMappings().stream()
                .map(ShowroomHallProductMapping::productId)
                .toList());
        List<ShowroomHallProductMapping> secondHallMappings = contentService.getHall(secondHallId).productMappings();
        assertEquals(List.of(retainedProductId, frozenProductId), secondHallMappings.stream()
                .map(ShowroomHallProductMapping::productId)
                .toList());
        assertEquals(0, bd("0.500000").compareTo(secondHallMappings.get(1).layoutY()));
        assertEquals(0, bd("0.500000").compareTo(secondHallMappings.get(1).layoutHeight()));
    }

    @Test
    void freezeWithoutHallShouldRoundTripWithoutCreatingHallMappings() {
        Long productId = createProduct("freeze-no-hall");

        ShowroomProductFreezeResult freezeResult = contentService.freezeProduct(productId, 901L);
        ShowroomProductFreezeResult unfreezeResult = contentService.unfreezeProduct(productId, 902L);

        assertEquals(List.of(), freezeResult.affectedHallIds());
        assertEquals(List.of(), unfreezeResult.affectedHallIds());
        assertFalse(contentService.getProduct(productId).frozen());
        assertTrue(contentService.listHalls().stream()
                .flatMap(hall -> hall.productMappings().stream())
                .noneMatch(mapping -> productId.equals(mapping.productId())));
    }

    @Test
    void frozenProductsShouldNotBeSelectableOrSavedIntoHallMappings() {
        Long productId = createProduct("freeze-blocked");
        Long hallId = contentService.createHall("freeze-blocked-hall", "冻结拦截展柜", "Freeze Blocked Hall", "", "")
                .hallId();

        contentService.freezeProduct(productId, 901L);

        assertTrue(contentService.listHallProductOptions().stream()
                .noneMatch(option -> productId.equals(option.productId())));
        IllegalStateException blocked = assertThrows(IllegalStateException.class,
                () -> contentService.replaceHallItemMappings(hallId, List.of(
                        new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_PRODUCT, productId, 1))));
        assertTrue(blocked.getMessage().contains("SHOWROOM_PRODUCT_FROZEN"));
    }

    @Test
    void repeatedFreezeAndUnfreezeShouldFailFast() {
        Long productId = createProduct("freeze-repeat");

        contentService.freezeProduct(productId, 901L);
        IllegalStateException alreadyFrozen = assertThrows(IllegalStateException.class,
                () -> contentService.freezeProduct(productId, 901L));
        assertTrue(alreadyFrozen.getMessage().contains("SHOWROOM_PRODUCT_ALREADY_FROZEN"));

        contentService.unfreezeProduct(productId, 902L);
        IllegalStateException notFrozen = assertThrows(IllegalStateException.class,
                () -> contentService.unfreezeProduct(productId, 902L));
        assertTrue(notFrozen.getMessage().contains("SHOWROOM_PRODUCT_NOT_FROZEN"));
    }

    private Long createProduct(String code) {
        return contentService.saveProductDraft(new ShowroomProductDraft(null, code, "产品" + code,
                "Product " + code, Map.of(
                "owner_company_id", "1",
                "product_owner_type", "YINGTAI",
                "lifecycle_stage", "REGISTERED"))).productId();
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
