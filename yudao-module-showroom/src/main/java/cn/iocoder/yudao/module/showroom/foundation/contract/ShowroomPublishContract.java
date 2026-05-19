package cn.iocoder.yudao.module.showroom.foundation.contract;

import java.util.Set;

public final class ShowroomPublishContract {

    private static final Set<String> REQUIRED_PRODUCT_PUBLISH_FIELDS = Set.of("name_cn", "name_en");

    private ShowroomPublishContract() {
    }

    public static Set<String> requiredProductPublishFields() {
        return REQUIRED_PRODUCT_PUBLISH_FIELDS;
    }

}
