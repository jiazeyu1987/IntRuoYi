package cn.iocoder.yudao.module.showroom.content.model;

import java.util.Optional;

public record ShowroomProductSnapshot(Long productId, Long productMasterId, String productCode, Optional<Long> currentRevisionId,
                                      boolean incomplete, boolean live) {

    public ShowroomProductSnapshot(Long productId, String productCode, Optional<Long> currentRevisionId,
                                   boolean incomplete, boolean live) {
        this(productId, null, productCode, currentRevisionId, incomplete, live);
    }
}
