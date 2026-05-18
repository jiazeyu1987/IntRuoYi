package cn.iocoder.yudao.module.showroom.content.model;

import java.util.Map;

public record ShowroomProductDraft(Long productId, String productCode, String nameCn, String nameEn,
                                   Map<String, String> fields) {
}
