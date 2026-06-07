package cn.iocoder.yudao.module.showroom.content.model;

import java.util.List;

public record ShowroomMdmProductMappingPreview(String mappingHash, int totalCount, int createCount,
                                               int updateCount, int linkedCount, int failureCount,
                                               List<Row> rows) {

    public record Row(Long showroomProductId, Long productMasterId, String productCode, String nameCn,
                      String nameEn, String modelSpecification, String category, String action,
                      String failureReason) {
    }

}
