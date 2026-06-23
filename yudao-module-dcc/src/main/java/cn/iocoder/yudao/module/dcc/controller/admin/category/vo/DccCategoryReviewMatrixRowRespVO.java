package cn.iocoder.yudao.module.dcc.controller.admin.category.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DccCategoryReviewMatrixRowRespVO {

    private Long categoryId;
    private String code;
    private String name;
    private Boolean active;
    private Boolean configured;
    private Integer routeVersionNo;
    private LocalDateTime effectiveTime;
    private String remark;
    private List<Long> signoffPositionIds;
    private List<String> signoffPositionNames;
    private List<Long> approvalPositionIds;
    private List<String> approvalPositionNames;
    private String viewRuleSummary;
    private List<Subject> viewSubjects;
    private String pendingPreviewRuleSummary;
    private List<String> downloadRuleSubjects;
    private String downloadRuleSummary;
    private List<Risk> risks;

    @Data
    public static class Subject {
        private Long userId;
        private String userName;
        private String source;
        private Integer stageNo;
        private String stageName;
        private Long positionId;
        private String positionName;
        private String reason;
    }

    @Data
    public static class Risk {
        private String code;
        private String message;
        private String severity;
        private Boolean blocking;
    }
}
