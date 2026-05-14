package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Schema(description = "管理后台 - MES 批记录模板导入解析 Response VO")
@Data
@Accessors(chain = true)
public class MesProBatchRecordTemplateImportParseRespVO {

    private Long importId;

    private String importNo;

    private String sourceFileName;

    private String sourceExtension;

    private Integer tableCount;

    private List<Candidate> candidates;

    @Data
    @Accessors(chain = true)
    public static class Candidate {
        private Long id;
        private String templateCode;
        private String templateName;
        private Long importId;
        private Integer sort;
        private Integer status;
        private Long processId;
        private String processName;
        private String productName;
        private Integer sourceTableIndex;
        private String tableTitle;
        private Integer rowCount;
        private Integer columnCount;
        private String sheetLayoutJson;
        private String metaJson;
        private String remark;
    }
}
