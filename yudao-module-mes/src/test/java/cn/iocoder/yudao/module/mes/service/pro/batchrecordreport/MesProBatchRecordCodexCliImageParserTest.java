package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CODEX_TIMEOUT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
                    echo {"type":"item.completed","item":{"type":"agent_message","text":"{\\"confidence\\":0.95,\\"issues\\":[],\\"tables\\":[{\\"title\\":\\"Test Table\\",\\"templateName\\":\\"Test Table\\",\\"productName\\":\\"\\",\\"rows\\":[{\\"cells\\":[{\\"text\\":\\"A\\",\\"rowSpan\\":1,\\"colSpan\\":1}]}]}]}"}}
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordCodexCliImageParser parser = new MesProBatchRecordCodexCliImageParser();
            setField(parser, "codexCommand", cmdScript.toString());
            setField(parser, "codexModel", "");
            setField(parser, "timeoutMs", 5000L);
            setField(parser, "minConfidence", 0.6D);

            List<MesProBatchRecordParsedTable> tables = parser.parse("sample.png", PNG_BYTES);

            assertEquals(1, tables.size());
            assertEquals("Test Table", tables.get(0).getTableTitle());
            assertEquals(1, tables.get(0).getRowCount());
            assertEquals(1, tables.get(0).getColumnCount());
            assertEquals("A", tables.get(0).getRows().get(0).get(0).getText());
        } finally {
            Files.deleteIfExists(cmdScript);
            Files.deleteIfExists(tempDir);
        }
    }

    @Test
    void parse_timesOutWhenProcessExceedsBudget() throws Exception {
        Path tempDir = Files.createTempDirectory("fake-codex-cli-timeout-");
        Path cmdScript = tempDir.resolve("fake-codex-timeout.cmd");
        try {
            Files.writeString(cmdScript, """
                    @echo off
                    more >nul
                    powershell -NoProfile -Command "Start-Sleep -Seconds 3"
                    echo {"type":"item.completed","item":{"type":"agent_message","text":"{\\"confidence\\":0.95,\\"issues\\":[],\\"tables\\":[{\\"title\\":\\"Late Table\\",\\"templateName\\":\\"Late Table\\",\\"productName\\":\\"\\",\\"rows\\":[{\\"cells\\":[{\\"text\\":\\"A\\",\\"rowSpan\\":1,\\"colSpan\\":1}]}]}]}"}}
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordCodexCliImageParser parser = new MesProBatchRecordCodexCliImageParser();
            setField(parser, "codexCommand", cmdScript.toString());
            setField(parser, "codexModel", "");
            setField(parser, "timeoutMs", 500L);
            setField(parser, "minConfidence", 0.6D);

            ServiceException exception = assertThrows(ServiceException.class,
                    () -> parser.parse("sample.png", PNG_BYTES));

            assertEquals(PRO_BATCH_RECORD_REPORT_IMAGE_CODEX_TIMEOUT.getCode(), exception.getCode());
        } finally {
            Files.deleteIfExists(cmdScript);
            Files.deleteIfExists(tempDir);
        }
    }

    @Test
    void parse_passesEphemeralFlagToCodexCommand() throws Exception {
        Path tempDir = Files.createTempDirectory("fake-codex-cli-ephemeral-");
        Path cmdScript = tempDir.resolve("fake-codex-ephemeral.cmd");
        Path argsFile = tempDir.resolve("args.txt");
        try {
            Files.writeString(cmdScript, """
                    @echo off
                    setlocal
                    set "OUT=%~dp0args.txt"
                    > "%OUT%" echo %*
                    more >nul
                    echo {"type":"item.completed","item":{"type":"agent_message","text":"{\\"confidence\\":0.95,\\"issues\\":[],\\"tables\\":[{\\"title\\":\\"Test Table\\",\\"templateName\\":\\"Test Table\\",\\"productName\\":\\"\\",\\"rows\\":[{\\"cells\\":[{\\"text\\":\\"A\\",\\"rowSpan\\":1,\\"colSpan\\":1}]}]}]}"}}
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordCodexCliImageParser parser = new MesProBatchRecordCodexCliImageParser();
            setField(parser, "codexCommand", cmdScript.toString());
            setField(parser, "codexModel", "");
            setField(parser, "timeoutMs", 5000L);
            setField(parser, "minConfidence", 0.6D);

            parser.parse("sample.png", PNG_BYTES);

            String args = new String(Files.readAllBytes(argsFile), StandardCharsets.ISO_8859_1);
            assertEquals(true, args.contains("--ephemeral"));
            assertEquals(false, args.contains(" -C "));
        } finally {
            Files.deleteIfExists(cmdScript);
            Files.deleteIfExists(argsFile);
            Files.deleteIfExists(tempDir);
        }
    }

    @Test
    void parse_usesStructureFirstChinesePromptContract() throws Exception {
        var promptField = MesProBatchRecordCodexCliImageParser.class.getDeclaredField("PROMPT");
        promptField.setAccessible(true);
        String prompt = (String) promptField.get(null);

        assertEquals(true, prompt.contains("你正在把一张电子批记录图片识别成系统报表表格。"));
        assertEquals(true, prompt.contains("只返回符合 schema 的 JSON"));
        assertEquals(true, prompt.contains("rowSpan 和 colSpan 至少为 1"));
        assertEquals(true, prompt.contains("issues 列出不确定点"));
    }

    @Test
    void buildCommand_doesNotAppendWorkingDirectoryFlagWhenConfigBlank() throws Exception {
        MesProBatchRecordCodexCliImageParser parser = new MesProBatchRecordCodexCliImageParser();
        setField(parser, "codexModel", "");
        setField(parser, "codexReasoningEffort", "minimal");
        setField(parser, "codexWorkingDirectory", "   ");

        List<String> command = buildCommand(parser);

        assertEquals(false, command.contains("-C"));
    }

    @Test
    void buildCommand_appendsWorkingDirectoryFlagWhenConfigProvided() throws Exception {
        MesProBatchRecordCodexCliImageParser parser = new MesProBatchRecordCodexCliImageParser();
        setField(parser, "codexModel", "");
        setField(parser, "codexReasoningEffort", "minimal");
        setField(parser, "codexWorkingDirectory", "D:\\ProjectPackage\\Int\\IntRuoyi");

        List<String> command = buildCommand(parser);

        assertEquals(true, command.contains("-C"));
        assertEquals("D:\\ProjectPackage\\Int\\IntRuoyi", command.get(command.indexOf("-C") + 1));
    }

    @Test
    void codexWorkingDirectoryProperty_defaultsToBlankSoCFlagNeedsExplicitConfig() throws Exception {
        var field = MesProBatchRecordCodexCliImageParser.class.getDeclaredField("codexWorkingDirectory");
        Value value = field.getAnnotation(Value.class);

        assertEquals("${yudao.mes.batch-record-report.image.codex-working-directory:}", value.value());
    }

    @Test
    void timeoutDefault_restoresConservativeBudget() throws Exception {
        var field = MesProBatchRecordCodexCliImageParser.class.getDeclaredField("DEFAULT_TIMEOUT_MS");
        field.setAccessible(true);

        assertEquals(600000L, field.getLong(null));
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        var field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private static List<String> buildCommand(MesProBatchRecordCodexCliImageParser parser) throws Exception {
        var method = MesProBatchRecordCodexCliImageParser.class.getDeclaredMethod("buildCommand", Path.class, Path.class);
        method.setAccessible(true);
        return (List<String>) method.invoke(parser, Path.of("sample.png"), Path.of("schema.json"));
    }
}
