package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordRouteARecognizerTest {

    private static final Path PILOT_SAMPLE = Path.of(
            "C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01\uFF08A 1\uFF09\u7403\u56CA\u6269\u5F20\u538B\u529B\u6CF5\u751F\u4EA7\u8BB0\u5F55(1).doc");

    private final MesProBatchRecordRouteARecognizer recognizer =
            new MesProBatchRecordRouteARecognizer(new MesProBatchRecordDocParser());

    @Test
    void recognizePilotSample_returnsFifteenBusinessTemplates() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);

        List<MesProBatchRecordParsedTable> tables = recognizer.recognize(bytes);

        assertEquals(15, tables.size());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals(15, tables.get(14).getSourceTableIndex());
        assertEquals("产品信息", tables.get(0).getTableTitle());
        assertFalse(tables.get(0).getTableTitle().isBlank());
        assertTrue(tables.stream().allMatch(table -> !table.getRows().isEmpty()));
    }

    @Test
    void recognize_invalidDocBytes_failFast() {
        ServiceException exception = assertThrows(ServiceException.class,
                () -> recognizer.recognize("not-a-doc".getBytes(StandardCharsets.UTF_8)));

        assertEquals(PRO_BATCH_RECORD_REPORT_PARSE_FAILED.getCode(), exception.getCode());
    }
}
