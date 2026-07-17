package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportCellRuleVO;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void buildSuggestions_includesStructuredHeaderBlankCellsWithEntryCues() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"设备编码"},
                        "1":{"text":"设备名称"},
                        "2":{"text":"设备型号"},
                        "3":{"text":"设备编号"},
                        "4":{"text":"是否在计量效期内"},
                        "5":{"text":"","fillForm":{"field":"ebr_r0_c5","component":"Input","componentFlag":"input-text"}},
                        "6":{"text":"操作人"},
                        "7":{"text":"","fillForm":{"field":"ebr_r0_c7","component":"Input","componentFlag":"input-text"}},
                        "8":{"text":"复核人"},
                        "9":{"text":"","fillForm":{"field":"ebr_r0_c9","component":"Input","componentFlag":"input-text"}}
                      }
                    }
                  }
                }
                """);

        List<BatchRecordReportCellRuleVO> suggestions = MesProBatchRecordCellRuleSupport.buildSuggestions(root);

        assertTrue(suggestions.stream().anyMatch(item -> item.getRowIndex() == 0 && item.getColumnIndex() == 5),
                "entry-cue blank should appear in suggestions");
        assertEquals("BOOLEAN", findRule(suggestions, 0, 5).getValueType());
        assertEquals("操作人", findRule(suggestions, 0, 7).getLabel());
        assertEquals("复核人", findRule(suggestions, 0, 9).getLabel());
    }

    @Test
    void buildSuggestions_includesStaticCheckboxTextCellsAsBooleanCandidates() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"操作日期"},
                        "1":{"text":"物料编码"},
                        "2":{"text":"物料名称"},
                        "3":{"text":"批号"}
                      }
                    },
                    "1":{
                      "cells":{
                        "0":{"text":""},
                        "1":{"text":"/"},
                        "2":{"text":"□30atm压力表"},
                        "3":{"text":""}
                      }
                    },
                    "2":{
                      "cells":{
                        "0":{"text":""},
                        "1":{"text":"/"},
                        "2":{"text":"□40atm压力表"},
                        "3":{"text":""}
                      }
                    },
                    "3":{
                      "cells":{
                        "0":{"text":"检查结果"},
                        "1":{"text":"□是 □否"}
                      }
                    }
                  }
                }
                """);

        List<BatchRecordReportCellRuleVO> suggestions = MesProBatchRecordCellRuleSupport.buildSuggestions(root);

        BatchRecordReportCellRuleVO pressure30 = findRule(suggestions, 1, 2);
        assertEquals("BOOLEAN", pressure30.getValueType());
        assertEquals("checkbox", pressure30.getComponentFlag());
        assertEquals("30atm压力表", pressure30.getLabel());
        assertEquals(3, MesProBatchRecordCellRuleSupport.countUnreviewedFillableCells(root));

        JSONObject checkboxCell = MesProBatchRecordCellRuleSupport.requireCell(root, 1, 2);
        MesProBatchRecordCellRuleSupport.ensureManualFillForm(pressure30, checkboxCell, "REPORT-CHECK");
        JSONObject fillForm = checkboxCell.getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY);
        assertEquals("checkbox", fillForm.getString("componentFlag"));
        assertEquals(Boolean.FALSE, fillForm.get("value"));
        assertEquals(Boolean.FALSE, fillForm.get("defaultValue"));
    }

    @Test
    void buildSuggestions_includesMultilineStaticCheckboxTextCellsAsBooleanCandidates() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"检查要求"},
                        "1":{"text":"结果"},
                        "2":{"text":"操作人/日期"}
                      }
                    },
                    "1":{
                      "cells":{
                        "0":{"text":"工作场所无上批遗留的产品、文件或与本批产品生产无关的物料。"},
                        "1":{"text":"□符合要求\\n□不符合要求"},
                        "2":{"text":""}
                      }
                    },
                    "2":{
                      "cells":{
                        "0":{"text":"损耗描述：\\n不合格日期\\n处置方式\\n\\n□报废  □其他：________________\\n□报废  □其他：________________"},
                        "1":{"text":"封口热合机：□A05199"},
                        "2":{"text":"☑关键/特殊工序"}
                      }
                    }
                  }
                }
                """);

        List<BatchRecordReportCellRuleVO> suggestions = MesProBatchRecordCellRuleSupport.buildSuggestions(root);

        BatchRecordReportCellRuleVO resultRule = findRule(suggestions, 1, 1);
        assertEquals("BOOLEAN", resultRule.getValueType());
        assertEquals("checkbox", resultRule.getComponentFlag());
        assertEquals("符合要求 不符合要求", resultRule.getLabel());

        MesProBatchRecordCellRuleSupport.ensureStaticCheckboxFillableCells(root, "REPORT-CHECK");
        JSONObject resultCell = MesProBatchRecordCellRuleSupport.requireCell(root, 1, 1);
        assertEquals("checkbox", resultCell
                .getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY)
                .getString("componentFlag"));
        assertEquals(Boolean.FALSE, resultCell
                .getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY)
                .get("defaultValue"));

        assertTrue(!MesProBatchRecordCellRuleSupport.requireCell(root, 2, 0)
                .containsKey(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY));
        assertTrue(!MesProBatchRecordCellRuleSupport.requireCell(root, 2, 1)
                .containsKey(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY));
        assertTrue(!MesProBatchRecordCellRuleSupport.requireCell(root, 2, 2)
                .containsKey(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY));
    }

    @Test
    void buildSuggestions_includesAlphanumericCodeCheckboxGroups() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"光固机设备编码"},
                        "1":{"text":"是否在计量效期内"}
                      }
                    },
                    "1":{
                      "cells":{
                        "0":{"text":"□A05075\\n(A05059"},
                        "1":{"text":"□是 □否"}
                      }
                    }
                  }
                }
                """);

        List<BatchRecordReportCellRuleVO> suggestions = MesProBatchRecordCellRuleSupport.buildSuggestions(root);

        BatchRecordReportCellRuleVO equipmentCodeRule = findRule(suggestions, 1, 0);
        assertEquals("BOOLEAN", equipmentCodeRule.getValueType());
        assertEquals("checkbox", equipmentCodeRule.getComponentFlag());
        assertEquals("A05075 (A05059", equipmentCodeRule.getLabel());

        MesProBatchRecordCellRuleSupport.ensureStaticCheckboxFillableCells(root, "REPORT-LIGHT-CURE");
        JSONObject equipmentCodeCell = MesProBatchRecordCellRuleSupport.requireCell(root, 1, 0);
        assertEquals("checkbox", equipmentCodeCell
                .getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY)
                .getString("componentFlag"));
        assertEquals(Boolean.FALSE, equipmentCodeCell
                .getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY)
                .get("defaultValue"));
    }

    @Test
    void ensureStaticCheckboxFillableCells_promotesLegacyStaticCheckboxTextForRuntimeSnapshot() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"物料名称"},
                        "1":{"text":"□30atm压力表"},
                        "2":{"text":"封口热合机：□A05199"},
                        "3":{"text":"☑关键/特殊工序"}
                      }
                    },
                    "1":{
                      "cells":{
                        "0":{"text":"结果"},
                        "1":{"text":"□是 □否"}
                      }
                    }
                  }
                }
                """);

        MesProBatchRecordCellRuleSupport.ensureStaticCheckboxFillableCells(root, "REPORT-CHECK");

        JSONObject pressureCell = MesProBatchRecordCellRuleSupport.requireCell(root, 0, 1);
        JSONObject pressureFillForm = pressureCell.getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY);
        JSONObject pressureRule = pressureCell.getJSONObject(MesProBatchRecordCellRuleSupport.CELL_RULE_KEY);
        assertNotNull(pressureFillForm);
        assertNotNull(pressureRule);
        assertEquals("checkbox", pressureFillForm.getString("componentFlag"));
        assertEquals(Boolean.FALSE, pressureFillForm.get("value"));
        assertEquals("30atm压力表", pressureFillForm.getString("labelText"));
        assertEquals("BOOLEAN", pressureRule.getString("valueType"));
        assertEquals("checkbox", pressureRule.getString("componentFlag"));
        assertEquals(true, pressureRule.getBoolean("reviewed"));

        JSONObject yesNoCell = MesProBatchRecordCellRuleSupport.requireCell(root, 1, 1);
        assertEquals("checkbox", yesNoCell
                .getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY)
                .getString("componentFlag"));
        assertEquals("是 否", yesNoCell
                .getJSONObject(MesProBatchRecordCellRuleSupport.CELL_RULE_KEY)
                .getString("label"));

        assertTrue(!MesProBatchRecordCellRuleSupport.requireCell(root, 0, 2)
                .containsKey(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY));
        assertTrue(!MesProBatchRecordCellRuleSupport.requireCell(root, 0, 3)
                .containsKey(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY));
    }

    @Test
    void buildSuggestions_infersCommonFormatAndRangeConstraintsAcrossBatchAndExtraForms() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"生产数量（pcs）"},
                        "1":{"text":"","fillForm":{"field":"ebr_r0_c1","component":"Input","componentFlag":"input-text"}},
                        "2":{"text":"操作日期"},
                        "3":{"text":"","fillForm":{"field":"ebr_r0_c3","component":"Input","componentFlag":"input-text"}}
                      }
                    },
                    "1":{
                      "cells":{
                        "0":{"text":"温度(℃)"},
                        "1":{"text":"","fillForm":{"field":"ebr_r1_c1","component":"Input","componentFlag":"input-text"}},
                        "2":{"text":"压力(MPa)"},
                        "3":{"text":"","fillForm":{"field":"ebr_r1_c3","component":"Input","componentFlag":"input-text"}}
                      }
                    },
                    "2":{
                      "cells":{
                        "0":{"text":"损耗数量"},
                        "1":{"text":"","fillForm":{"field":"ebr_r2_c1","component":"Input","componentFlag":"input-text"}},
                        "2":{"text":"处置描述"},
                        "3":{"text":"","fillForm":{"field":"ebr_r2_c3","component":"Input","componentFlag":"input-textarea"}}
                      }
                    }
                  }
                }
                """);

        List<BatchRecordReportCellRuleVO> suggestions = MesProBatchRecordCellRuleSupport.buildSuggestions(root);

        BatchRecordReportCellRuleVO productionQuantity = findRule(suggestions, 0, 1);
        assertEquals("NUMBER", productionQuantity.getValueType());
        assertEquals("pcs", productionQuantity.getUnit());
        assertEquals(0, productionQuantity.getConstraints().get("min"));
        assertEquals(0, productionQuantity.getConstraints().get("scale"));

        BatchRecordReportCellRuleVO operationDate = findRule(suggestions, 0, 3);
        assertEquals("DATE", operationDate.getValueType());
        assertEquals("yyyy-MM-dd", operationDate.getConstraints().get("format"));

        BatchRecordReportCellRuleVO temperature = findRule(suggestions, 1, 1);
        assertEquals("NUMBER", temperature.getValueType());
        assertEquals("℃", temperature.getUnit());
        assertEquals(-50, temperature.getConstraints().get("min"));
        assertEquals(200, temperature.getConstraints().get("max"));
        assertEquals(1, temperature.getConstraints().get("scale"));

        BatchRecordReportCellRuleVO pressure = findRule(suggestions, 1, 3);
        assertEquals("NUMBER", pressure.getValueType());
        assertEquals("MPa", pressure.getUnit());
        assertEquals(0, pressure.getConstraints().get("min"));
        assertEquals(100, pressure.getConstraints().get("max"));
        assertEquals(3, pressure.getConstraints().get("scale"));

        BatchRecordReportCellRuleVO lossQuantity = findRule(suggestions, 2, 1);
        assertEquals("NUMBER", lossQuantity.getValueType());
        assertEquals(0, lossQuantity.getConstraints().get("min"));
        assertEquals(0, lossQuantity.getConstraints().get("scale"));

        BatchRecordReportCellRuleVO disposalDescription = findRule(suggestions, 2, 3);
        assertEquals("STRING", disposalDescription.getValueType());
        assertEquals("input-textarea", disposalDescription.getComponentFlag());
        assertEquals(1000, disposalDescription.getConstraints().get("maxLength"));
    }

    @Test
    void applyAutomaticSuggestions_setsRulesAfterWordImportWithoutMarkingUserReviewed() {
        JSONObject root = JSON.parseObject("""
                {
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"生产数量（pcs）"},
                        "1":{"text":"","fillForm":{"field":"ebr_r0_c1","component":"Input","componentFlag":"input-text"}},
                        "2":{"text":"操作日期"},
                        "3":{"text":"","fillForm":{"field":"ebr_r0_c3","component":"Input","componentFlag":"input-text"}},
                        "4":{"text":"已人工确认"},
                        "5":{"text":"","fillForm":{"field":"ebr_r0_c5","component":"Input","componentFlag":"input-text"},
                             "edhrCellRule":{"rowIndex":0,"columnIndex":5,"valueType":"STRING","componentFlag":"input-text","required":true,"label":"人工规则","constraints":{"maxLength":20},"source":"MANUAL","confidence":1.0,"reviewed":true}}
                      }
                    }
                  }
                }
                """);

        int appliedCount = MesProBatchRecordCellRuleSupport.applyAutomaticSuggestions(root, "REPORT-AUTO");

        assertEquals(2, appliedCount);
        JSONObject quantityCell = MesProBatchRecordCellRuleSupport.requireCell(root, 0, 1);
        JSONObject quantityRule = quantityCell.getJSONObject(MesProBatchRecordCellRuleSupport.CELL_RULE_KEY);
        assertEquals("NUMBER", quantityRule.getString("valueType"));
        assertEquals("input-number", quantityRule.getString("componentFlag"));
        assertEquals(false, quantityRule.getBoolean("reviewed"));
        assertEquals(0, quantityRule.getJSONObject("constraints").getInteger("min"));
        assertEquals("input-number", quantityCell
                .getJSONObject(MesProBatchRecordCellRuleSupport.FILL_FORM_KEY)
                .getString("componentFlag"));

        JSONObject dateCell = MesProBatchRecordCellRuleSupport.requireCell(root, 0, 3);
        JSONObject dateRule = dateCell.getJSONObject(MesProBatchRecordCellRuleSupport.CELL_RULE_KEY);
        assertEquals("DATE", dateRule.getString("valueType"));
        assertEquals("yyyy-MM-dd", dateRule.getJSONObject("constraints").getString("format"));

        JSONObject reviewedRule = MesProBatchRecordCellRuleSupport.requireCell(root, 0, 5)
                .getJSONObject(MesProBatchRecordCellRuleSupport.CELL_RULE_KEY);
        assertEquals("人工规则", reviewedRule.getString("label"));
        assertEquals(20, reviewedRule.getJSONObject("constraints").getInteger("maxLength"));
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
