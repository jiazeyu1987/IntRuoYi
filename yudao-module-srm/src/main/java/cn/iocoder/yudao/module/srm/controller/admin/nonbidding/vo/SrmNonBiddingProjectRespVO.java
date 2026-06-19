package cn.iocoder.yudao.module.srm.controller.admin.nonbidding.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class SrmNonBiddingProjectRespVO {

    private Long id;
    private String projectNo;
    private String projectTitle;
    private String projectType;
    private String projectTypeLabel;
    private String projectStatus;
    private String projectStatusLabel;
    private Long sourcePlanId;
    private String sourcePlanNo;
    private BigDecimal expectedAmount;
    private LocalDateTime quoteStartTime;
    private LocalDateTime quoteEndTime;
    private String publishAttachmentUrl;
    private LocalDateTime publishedTime;
    private Long dealQuoteId;
    private Long dealSupplierId;
    private String dealSupplierName;
    private BigDecimal dealAmount;
    private String dealRemark;
    private LocalDateTime dealTime;
    private Long contractId;
    private LocalDateTime createTime;
    private List<Line> lines;
    private List<SupplierScope> supplierScopes;
    private List<Quote> quotes;

    @Data
    public static class Line {
        private Long id;
        private Long sourcePlanLineId;
        private String lineNo;
        private Long materialId;
        private String materialCode;
        private String materialName;
        private BigDecimal quantity;
        private String unit;
        private LocalDate requiredDate;
    }

    @Data
    public static class SupplierScope {
        private Long id;
        private Long supplierId;
        private String supplierName;
    }

    @Data
    public static class Quote {
        private Long id;
        private Long supplierId;
        private String supplierName;
        private BigDecimal quoteAmount;
        private String quoteStatus;
        private String attachmentUrl;
        private String quotedName;
        private LocalDateTime quotedTime;
        private List<QuoteLine> lines;
    }

    @Data
    public static class QuoteLine {
        private Long id;
        private Long projectLineId;
        private Long materialId;
        private String materialCode;
        private String materialName;
        private BigDecimal quantity;
        private String unit;
        private BigDecimal unitPrice;
        private BigDecimal lineAmount;
    }
}
