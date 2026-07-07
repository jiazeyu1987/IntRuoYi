package cn.iocoder.yudao.module.showroom.content.model;

import java.math.BigDecimal;

public record ShowroomProductFrozenHallPlacement(Long productId, Long hallId, Integer displayOrder,
                                                 BigDecimal layoutX, BigDecimal layoutY,
                                                 BigDecimal layoutWidth, BigDecimal layoutHeight) {

    public ShowroomProductFrozenHallPlacement {
        layoutX = normalize(layoutX);
        layoutY = normalize(layoutY);
        layoutWidth = normalize(layoutWidth);
        layoutHeight = normalize(layoutHeight);
    }

    public ShowroomHallProductMapping asProductMapping() {
        return new ShowroomHallProductMapping(productId, displayOrder, layoutX, layoutY, layoutWidth, layoutHeight);
    }

    public ShowroomHallItemMapping asHallItemMapping() {
        return new ShowroomHallItemMapping(ShowroomHallItemMapping.TYPE_PRODUCT, productId,
                displayOrder, layoutX, layoutY, layoutWidth, layoutHeight);
    }

    private static BigDecimal normalize(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros();
    }
}
