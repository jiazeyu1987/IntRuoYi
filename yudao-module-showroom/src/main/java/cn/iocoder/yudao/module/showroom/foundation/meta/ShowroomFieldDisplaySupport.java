package cn.iocoder.yudao.module.showroom.foundation.meta;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanySnapshot;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomApprovalPreviewRow;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class ShowroomFieldDisplaySupport {

    private static final String TARGET_COMPANY = "COMPANY";
    private static final String TARGET_PRODUCT = "PRODUCT";

    private static final Map<String, String> COMPANY_FIELD_LABELS = Map.ofEntries(
            Map.entry("development_history", "发展历程"),
            Map.entry("park_introduction", "园区介绍"),
            Map.entry("incubation_platform", "孵化平台"),
            Map.entry("subsidiary_overview", "子公司概览"),
            Map.entry("stock_info", "上市信息"),
            Map.entry("cover_image", "公司封面"),
            Map.entry("core_manufacturing_capability", "核心制造能力"),
            Map.entry("honors_awards", "荣誉资质")
    );

    private static final Map<String, String> PRODUCT_FIELD_LABELS = Map.ofEntries(
            Map.entry("name_cn", "中文名称"),
            Map.entry("name_en", "英文名称"),
            Map.entry("owner_company_id", "所属公司"),
            Map.entry("product_owner_type", "产品归属/类型"),
            Map.entry("lifecycle_stage", "生命周期"),
            Map.entry("target_market", "目标市场"),
            Map.entry("pipeline_layout", "管线布局"),
            Map.entry("indication_content", "适应症"),
            Map.entry("core_selling_points", "核心卖点"),
            Map.entry("model_specification", "型号规格"),
            Map.entry("cover_image", "封面"),
            Map.entry("registration_certificate", "注册证"),
            Map.entry("clinical_effect", "临床效果"),
            Map.entry("fim_status", "FIM状态")
    );

    private ShowroomFieldDisplaySupport() {
    }

    public static String fieldLabel(String targetType, String fieldCode) {
        if (TARGET_COMPANY.equals(targetType)) {
            String label = COMPANY_FIELD_LABELS.get(fieldCode);
            if (label == null) {
                throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unknown company field " + fieldCode);
            }
            return label;
        }
        if (TARGET_PRODUCT.equals(targetType)) {
            String label = PRODUCT_FIELD_LABELS.get(fieldCode);
            if (label == null) {
                ShowroomFieldCatalog.productField(fieldCode);
                throw new IllegalStateException(
                        "SHOWROOM_TARGET_NOT_FOUND: unsupported product field label " + fieldCode);
            }
            return label;
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unsupported field label target type "
                + targetType);
    }

    public static String formatJsonWrappedFieldValue(String targetType, String fieldCode, String jsonValue,
                                                     ShowroomPersistentContentService contentService) {
        return formatStoredFieldValue(targetType, fieldCode, unwrapJsonFieldValue(fieldCode, jsonValue), contentService);
    }

    public static String formatStoredFieldValue(String targetType, String fieldCode, String rawValue,
                                                ShowroomPersistentContentService contentService) {
        if (!hasText(rawValue)) {
            return "空";
        }
        if (TARGET_COMPANY.equals(targetType)) {
            return rawValue;
        }
        if (TARGET_PRODUCT.equals(targetType)) {
            return formatProductFieldValue(fieldCode, rawValue, contentService);
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unsupported display target type " + targetType);
    }

    public static List<ShowroomApprovalPreviewRow> buildPreviewRows(String targetType, Map<String, String> liveFields,
                                                                    Map<String, String> targetFields,
                                                                    ShowroomPersistentContentService contentService) {
        LinkedHashSet<String> fieldCodes = new LinkedHashSet<>();
        fieldCodes.addAll(targetFields.keySet());
        fieldCodes.addAll(liveFields.keySet());
        return fieldCodes.stream()
                .map(fieldCode -> new ShowroomApprovalPreviewRow(fieldCode,
                        fieldLabel(targetType, fieldCode),
                        formatStoredFieldValue(targetType, fieldCode, liveFields.get(fieldCode), contentService),
                        formatStoredFieldValue(targetType, fieldCode, targetFields.get(fieldCode), contentService)))
                .toList();
    }

    private static String unwrapJsonFieldValue(String fieldCode, String jsonValue) {
        if (!hasText(jsonValue)) {
            return "";
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = JsonUtils.parseObject(jsonValue, Map.class);
            if (payload == null || !payload.containsKey("value")) {
                throw new IllegalStateException(
                        "SHOWROOM_REQUIRED_FIELD_MISSING: approval display value missing for field " + fieldCode);
            }
            Object rawValue = payload.get("value");
            return rawValue == null ? "" : String.valueOf(rawValue);
        } catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "SHOWROOM_REQUIRED_FIELD_MISSING: invalid approval display json for field " + fieldCode, ex);
        }
    }

    private static String formatProductFieldValue(String fieldCode, String rawValue,
                                                  ShowroomPersistentContentService contentService) {
        if ("owner_company_id".equals(fieldCode)) {
            try {
                ShowroomCompanySnapshot company = contentService.getCompany(Long.valueOf(rawValue.trim()));
                return company.displayName();
            } catch (RuntimeException ignored) {
                return rawValue;
            }
        }
        if ("product_owner_type".equals(fieldCode)) {
            if ("YINGTAI".equalsIgnoreCase(rawValue)) {
                return "盈泰产品";
            }
            if ("SUBSIDIARY".equalsIgnoreCase(rawValue)) {
                return "子公司产品";
            }
        }
        if ("lifecycle_stage".equals(fieldCode)) {
            if ("REGISTERED".equalsIgnoreCase(rawValue)) {
                return "已注册";
            }
            if ("R_AND_D".equalsIgnoreCase(rawValue)) {
                return "研发中";
            }
        }
        return rawValue;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
