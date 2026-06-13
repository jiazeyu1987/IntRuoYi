package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportCellRuleVO;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MesProBatchRecordCellRuleSupportTest {

    @Test
    void buildSuggestions_prefersColumnDateHeaderForDenseProcessGrid() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"工序名称"},
                        "1":{"text":"操作人员"},
                        "2":{"text":"装配日期"},
                        "3":{"text":"工序名称"},
                        "4":{"text":"操作人员"},
                        "5":{"text":"装配日期"}
                      }
                    },
                    "1":{
                      "cells":{
                        "0":{"text":"粗洗"},
                        "1":{"text":"","fillForm":{"field":"ebr_r1_c1","component":"Input","componentFlag":"input-text"}},
                        "2":{"text":"","fillForm":{"field":"ebr_r1_c2","component":"Input","componentFlag":"input-text"}},
                        "3":{"text":"硅化II"},
                        "4":{"text":"","fillForm":{"field":"ebr_r1_c4","component":"Input","componentFlag":"input-text"}},
                        "5":{"text":"","fillForm":{"field":"ebr_r1_c5","component":"Input","componentFlag":"input-text"}}
                      }
                    }
                  }
                }
                """);

        List<BatchRecordReportCellRuleVO> suggestions = MesProBatchRecordCellRuleSupport.buildSuggestions(root);

        BatchRecordReportCellRuleVO leftDate = findRule(suggestions, 1, 2);
        BatchRecordReportCellRuleVO rightDate = findRule(suggestions, 1, 5);
        assertEquals("装配日期", leftDate.getLabel());
        assertEquals("DATE", leftDate.getValueType());
        assertEquals("装配日期", rightDate.getLabel());
        assertEquals("DATE", rightDate.getValueType());
    }

    @Test
    void toRuleJson_keepsAttachmentRuleForRequiredEvidence() {
        BatchRecordReportCellRuleVO rule = new BatchRecordReportCellRuleVO()
                .setRowIndex(1)
                .setColumnIndex(2)
                .setValueType("STRING")
                .setComponentFlag("upload-file")
                .setRequired(false)
                .setLabel("灭菌报告")
                .setConstraints(Map.of())
                .setAttachmentRule(Map.of(
                        "required", true,
                        "minCount", 1,
                        "attachmentType", "FILE",
                        "groupKey", "sterilization-report"))
                .setReviewed(true);

        JSONObject json = MesProBatchRecordCellRuleSupport.toRuleJson(rule);

        JSONObject attachmentRule = json.getJSONObject("attachmentRule");
        assertNotNull(attachmentRule);
        assertEquals(true, attachmentRule.getBoolean("required"));
        assertEquals(1, attachmentRule.getInteger("minCount"));
        assertEquals("FILE", attachmentRule.getString("attachmentType"));
        assertEquals("sterilization-report", attachmentRule.getString("groupKey"));
    }

    private BatchRecordReportCellRuleVO findRule(List<BatchRecordReportCellRuleVO> suggestions,
                                                 int rowIndex,
                                                 int columnIndex) {
        BatchRecordReportCellRuleVO rule = suggestions.stream()
                .filter(item -> item.getRowIndex() == rowIndex && item.getColumnIndex() == columnIndex)
                .findFirst()
                .orElse(null);
        assertNotNull(rule, "missing suggestion for row " + rowIndex + " column " + columnIndex);
        return rule;
    }
}
