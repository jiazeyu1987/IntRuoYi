package cn.iocoder.yudao.module.dcc.service.file;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_CONFIG_MISSING;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DccProductNameCodexCliClientImplTest {

    @Test
    void recognizeProductName_missingCodexCommandFailsFast() {
        DccProductNameRecognitionProperties properties = new DccProductNameRecognitionProperties();
        properties.setCodexCliCommand(" ");
        DccProductNameCodexCliClientImpl client = new DccProductNameCodexCliClientImpl(properties);

        assertServiceException(() -> client.recognizeProductName(new DccProductNameRecognitionCommand(
                        900L,
                        321L,
                        "6.4-51.xls",
                        "application/vnd.ms-excel",
                        new byte[] {1})),
                CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_CONFIG_MISSING,
                "codex-cli-command is required");
    }

    @Test
    void recognizeProductName_passesApprovalPolicyBeforeExecForCurrentCodexCli() {
        DccProductNameRecognitionProperties properties = new DccProductNameRecognitionProperties();
        properties.setCodexCliCommand(fakeCodexCliCommand());
        properties.setTimeoutSeconds(30);
        DccProductNameCodexCliClientImpl client = new DccProductNameCodexCliClientImpl(properties);

        String productName = client.recognizeProductName(new DccProductNameRecognitionCommand(
                900L,
                321L,
                "6.4-51.xls",
                "application/vnd.ms-excel",
                "产品名称：回归测试产品".getBytes(StandardCharsets.UTF_8)));

        assertEquals("回归测试产品", productName);
    }

    private String fakeCodexCliCommand() {
        Path javaBinary = Path.of(System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java");
        Path testClasses = Path.of("target", "test-classes").toAbsolutePath();
        return quote(javaBinary.toString()) + " -cp " + quote(testClasses.toString())
                + " cn.iocoder.yudao.module.dcc.service.file.DccProductNameCodexCliTestMain";
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private String quote(String value) {
        return "\"" + value + "\"";
    }
}
