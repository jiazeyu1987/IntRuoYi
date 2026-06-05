package cn.iocoder.yudao.module.dcc.service.file;

import org.junit.jupiter.api.Test;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_CONFIG_MISSING;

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
}
