package cn.iocoder.yudao.module.showroom.content.model;

import java.util.Optional;

public record ShowroomProductSnapshot(Long productId, String productCode, Optional<Long> currentRevisionId,
                                      boolean incomplete, boolean live) {
}
