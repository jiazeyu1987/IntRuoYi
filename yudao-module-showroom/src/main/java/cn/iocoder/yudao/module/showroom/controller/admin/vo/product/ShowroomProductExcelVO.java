package cn.iocoder.yudao.module.showroom.controller.admin.vo.product;

import cn.idev.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowroomProductExcelVO {

    @ExcelProperty("展品编码")
    private String productCode;

    @ExcelProperty("产品名-中文")
    private String nameCn;

    @ExcelProperty("产品名-英文")
    private String nameEn;

    @ExcelProperty("展柜名称")
    private String hallName;

    @ExcelProperty("持证公司")
    private String ownerCompanyName;

    @ExcelProperty("在售/在研")
    private String lifecycleStage;

    @ExcelProperty("BU")
    private String pipelineLayout;

    @ExcelProperty("在售国家")
    private String coreSellingPoints;

    @ExcelProperty("适应症")
    private String indicationContent;

    @ExcelProperty("型号规格")
    private String modelSpecification;

    @ExcelProperty("注册证信息")
    private String registrationCertificate;

    @ExcelProperty("奖项")
    private String awards;

    @ExcelProperty("原材料表单")
    private String rawMaterialSheet;
}
