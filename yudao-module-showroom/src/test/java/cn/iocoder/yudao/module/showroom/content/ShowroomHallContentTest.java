package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallProductMapping;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomContentService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomHallContentTest {

    private final ShowroomContentService contentService = new ShowroomContentService();

    @Test
    void hallProductMappingsShouldRequireExplicitDisplayOrderAndReadInOrder() {
        Long hallId = contentService.createHall("main", "主展厅", "主展厅").hallId();

        IllegalStateException missingOrder = assertThrows(IllegalStateException.class,
                () -> contentService.replaceHallProductMappings(hallId, List.of(
                        new ShowroomHallProductMapping(1002L, null))));
        assertTrue(missingOrder.getMessage().contains("SHOWROOM_REQUIRED_FIELD_MISSING"));

        contentService.replaceHallProductMappings(hallId, List.of(
                new ShowroomHallProductMapping(1002L, 20),
                new ShowroomHallProductMapping(1001L, 10)));

        assertEquals(List.of(1001L, 1002L), contentService.getHall(hallId).productMappings().stream()
                .map(ShowroomHallProductMapping::productId)
                .toList());
    }

}
