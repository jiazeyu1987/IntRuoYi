package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MesProBatchRecordCodexCliImageParserTest {

    private static final byte[] PNG_BYTES = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAusB9WnXl1QAAAAASUVORK5CYII=");

    @Test
    void parse_closesStdinSoCodexProcessCanFinish() throws Exception {
        Path tempDir = Files.createTempDirectory("fake-codex-cli-");
        Path cmdScript = tempDir.resolve("fake-codex.cmd");
        try {
            Files.writeString(cmdScript, """
                    @echo off
                    more >nul
                    echo {"type":"item.completed","item":{"type":"agent_message","text":"{\\"confidence\\":0.95,\\"issues\\":[],\\"tables\\":[{\\"title\\":\\"测试表\\",\\"templateName\\":\\"测试表\\",\\"productName\\":\\"\\",\\"rows\\":[{\\"cells\\":[{\\"text\\":\\"A\\",\\"rowSpan\\":1,\\"colSpan\\":1}]}]}]}"}}
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordCodexCliImageParser parser = new MesProBatchRecordCodexCliImageParser();
            setField(parser, "codexCommand", cmdScript.toString());
            setField(parser, "codexModel", "");
            setField(parser, "timeoutMs", 5000L);
            setField(parser, "minConfidence", 0.6D);

            List<MesProBatchRecordParsedTable> tables = parser.parse("sample.png", PNG_BYTES);

            assertEquals(1, tables.size());
            assertEquals("测试表", tables.get(0).getTableTitle());
            assertEquals(1, tables.get(0).getRowCount());
            assertEquals(1, tables.get(0).getColumnCount());
            assertEquals("A", tables.get(0).getRows().get(0).get(0).getText());
        } finally {
            Files.deleteIfExists(cmdScript);
            Files.deleteIfExists(tempDir);
        }
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        var field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
