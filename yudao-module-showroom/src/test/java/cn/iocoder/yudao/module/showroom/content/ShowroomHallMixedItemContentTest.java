package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomAwardDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallItemMapping;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomContentService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomHallMixedItemContentTest {

    private final ShowroomContentService contentService = new ShowroomContentService();

    @Test
    void hallShouldBindProductAndAwardAsSeparateMixedItems() {
        Long hallId = contentService.createHall("mixed", "混合展柜", "Mixed Hall", "混合展柜描述",
                "Mixed hall description").hallId();
        Long productId = contentService.saveProductDraft(new ShowroomProductDraft(null, "P-MIXED-001",
                "产品一", "Product One", Map.of("product_owner_type", "YINGTAI"))).productId();
        Long awardId = contentService.saveAwardDraft(new ShowroomAwardDraft(null, "AWARD-001",
                "创新奖", "", "中文讲解", "", "颁发单位", "2026", "/cover/award.png")).awardId();

        contentService.replaceHallItemMappings(hallId, List.of(
                new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_AWARD, awardId, 20),
                new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_PRODUCT, productId, 10)));

        assertEquals(List.of(ShowroomHallItemMapping.TYPE_PRODUCT, ShowroomHallItemMapping.TYPE_AWARD),
                contentService.getHall(hallId).itemMappings().stream()
                        .map(ShowroomHallItemMapping::itemType)
                        .toList());

        contentService.replaceHallItemCanvasLayout(hallId, List.of(
                new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_PRODUCT, productId, 10,
                        BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.5"), BigDecimal.ONE),
                new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_AWARD, awardId, 20,
                        new BigDecimal("0.5"), BigDecimal.ZERO, new BigDecimal("0.5"), BigDecimal.ONE)));

        assertEquals(new BigDecimal("0.5"), contentService.getHall(hallId).itemMappings().get(1).layoutX());
    }

    @Test
    void hallShouldRejectDuplicateMixedItemByTypeAndId() {
        Long hallId = contentService.createHall("mixed-duplicate", "重复展柜", "Duplicate Hall", "描述",
                "Description").hallId();
        Long awardId = contentService.saveAwardDraft(new ShowroomAwardDraft(null, "AWARD-002",
                "质量奖", "", "", "", "颁发单位", "2026", "/cover/award-2.png")).awardId();

        IllegalStateException duplicate = assertThrows(IllegalStateException.class,
                () -> contentService.replaceHallItemMappings(hallId, List.of(
                        new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_AWARD, awardId, 1),
                        new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_AWARD, awardId, 2))));

        assertTrue(duplicate.getMessage().contains("SHOWROOM_DUPLICATE_ITEM"));
    }
}
