package cn.iocoder.yudao.module.showroom.foundation.meta;

import cn.iocoder.yudao.module.showroom.foundation.enums.ShowroomFieldTierEnum;

import java.util.Map;

public final class ShowroomFieldCatalog {

    private static final Map<String, ShowroomFieldDefinition> PRODUCT_FIELDS = Map.ofEntries(
            basic("name_cn", true),
            basic("name_en", true),
            basic("owner_company_id", false),
            basic("product_owner_type", false),
            basic("lifecycle_stage", false),
            basic("target_market", false),
            basic("pipeline_layout", false),
            basic("indication_content", false),
            basic("core_selling_points", false),
            basic("model_specification", false),
            basic("cover_image", false),
            advanced("registration_certificate"),
            advanced("clinical_effect"),
            advanced("fim_status")
    );

    private ShowroomFieldCatalog() {
    }

    public static ShowroomFieldDefinition productField(String fieldCode) {
        ShowroomFieldDefinition definition = PRODUCT_FIELDS.get(fieldCode);
        if (definition == null) {
            throw new IllegalArgumentException("SHOWROOM_TARGET_NOT_FOUND: unknown product field " + fieldCode);
        }
        return definition;
    }

    public static Map<String, ShowroomFieldDefinition> productFields() {
        return PRODUCT_FIELDS;
    }

    private static Map.Entry<String, ShowroomFieldDefinition> basic(String code, boolean publishRequired) {
        return Map.entry(code, new ShowroomFieldDefinition(code, ShowroomFieldTierEnum.BASIC, publishRequired));
    }

    private static Map.Entry<String, ShowroomFieldDefinition> advanced(String code) {
        return Map.entry(code, new ShowroomFieldDefinition(code, ShowroomFieldTierEnum.ADVANCED, false));
    }

}
