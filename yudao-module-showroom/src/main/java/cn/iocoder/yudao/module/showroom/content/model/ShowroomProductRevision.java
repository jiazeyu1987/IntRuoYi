package cn.iocoder.yudao.module.showroom.content.model;

import java.util.Map;

public record ShowroomProductRevision(Long productId, Long revisionId, int revisionNo, String status,
                                      String nameCn, String nameEn, boolean incomplete,
                                      Map<String, String> fields) {
}
