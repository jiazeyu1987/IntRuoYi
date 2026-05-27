package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomHallProductMapping;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomContentService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomHallContentTest {

    private final ShowroomContentService contentService = new ShowroomContentService();

    @Test
    void hallProductMappingsShouldRequireExplicitDisplayOrderAndReadInOrder() {
        Long hallId = contentService.createHall("main", "主展厅", "Main Hall", "主展厅描述", "Main Hall Description")
                .hallId();

        IllegalStateException emptyMappings = assertThrows(IllegalStateException.class,
                () -> contentService.replaceHallProductMappings(hallId, List.of()));
        assertTrue(emptyMappings.getMessage().contains("SHOWROOM_REQUIRED_FIELD_MISSING"));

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

    @Test
    void hallListShouldSupportSearchDeleteAndMaximumPageSize() {
        IntStream.rangeClosed(1, 25).forEach(index ->
                contentService.createHall(
                        "hall-" + index,
                        "展厅" + index,
                        "Hall " + index,
                        "描述" + index,
                        "Description " + index));

        assertEquals(20, contentService.listHalls("", 1, 99).size());
        assertEquals(7, contentService.listHalls("hall-2", 1, 20).size());

        Long hallId = contentService.listHalls("hall-25", 1, 20).get(0).hallId();
        contentService.deleteHall(hallId);

        assertTrue(contentService.listHalls("hall-25", 1, 20).isEmpty());
        assertThrows(IllegalStateException.class, () -> contentService.getHall(hallId));
    }

}
