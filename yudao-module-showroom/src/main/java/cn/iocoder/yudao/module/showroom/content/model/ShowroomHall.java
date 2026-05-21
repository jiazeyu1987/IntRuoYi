package cn.iocoder.yudao.module.showroom.content.model;

import java.util.List;

public record ShowroomHall(Long hallId, String hallCode, String name, String nameEn, String description,
                           String descriptionEn,
                           List<ShowroomHallProductMapping> productMappings) {

    public ShowroomHall {
        productMappings = List.copyOf(productMappings);
    }

}
