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

    @ExcelProperty("产品编码")
    private String productCode;

    @ExcelProperty("中文名称")
    private String nameCn;

    @ExcelProperty("英文名称")
    private String nameEn;

    @ExcelProperty("所属公司")
    private String ownerCompanyName;

    @ExcelProperty("产品归属/类型")
    private String productOwnerType;

    @ExcelProperty("生命周期")
    private String lifecycleStage;

    @ExcelProperty("目标市场")
    private String targetMarket;

    @ExcelProperty("管线布局")
    private String pipelineLayout;

    @ExcelProperty("适应症")
    private String indicationContent;

    @ExcelProperty("核心卖点")
    private String coreSellingPoints;

    @ExcelProperty("型号规格")
    private String modelSpecification;

    @ExcelProperty("注册证")
    private String registrationCertificate;

    @ExcelProperty("临床效果")
    private String clinicalEffect;

    @ExcelProperty("FIM状态")
    private String fimStatus;
}
