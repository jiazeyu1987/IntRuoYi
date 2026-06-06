package cn.iocoder.yudao.module.showroom.content.model;

import java.util.List;
import java.util.Map;

public record ShowroomProductDraft(Long productId, String productCode, String nameCn, String nameEn,
                                   Map<String, String> fields, List<ShowroomProductAttachment> attachments) {

    public ShowroomProductDraft(Long productId, String productCode, String nameCn, String nameEn,
                                Map<String, String> fields) {
        this(productId, productCode, nameCn, nameEn, fields, List.of());
    }
}
