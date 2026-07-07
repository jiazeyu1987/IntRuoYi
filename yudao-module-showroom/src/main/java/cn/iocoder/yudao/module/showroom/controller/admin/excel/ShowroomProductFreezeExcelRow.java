package cn.iocoder.yudao.module.showroom.controller.admin.excel;

import cn.idev.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowroomProductFreezeExcelRow {

    public static final String SHEET_NAME = "冻结信息";

    @ExcelProperty(value = "展品编码", index = 0)
    private String productCode;

    @ExcelProperty(value = "展柜名称", index = 1)
    private String hallName;

    @ExcelProperty(value = "展示顺序", index = 2)
    private Integer displayOrder;

    @ExcelProperty(value = "布局X", index = 3)
    private BigDecimal layoutX;

    @ExcelProperty(value = "布局Y", index = 4)
    private BigDecimal layoutY;

    @ExcelProperty(value = "布局宽度", index = 5)
    private BigDecimal layoutWidth;

    @ExcelProperty(value = "布局高度", index = 6)
    private BigDecimal layoutHeight;
}
