package cn.iocoder.yudao.module.showroom.content.model;

import java.util.List;

public record ShowroomProductFreezeResult(Long productId, boolean frozen, List<Long> affectedHallIds) {

    public ShowroomProductFreezeResult {
        affectedHallIds = affectedHallIds == null ? List.of() : List.copyOf(affectedHallIds);
    }
}
