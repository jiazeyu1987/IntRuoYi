package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UploadMultipartLimitConfigTest {

    private static final Pattern MAX_FILE_SIZE_UNLIMITED =
            Pattern.compile("(?m)^\\s*max-file-size:\\s*-1\\s*(#.*)?$");
    private static final Pattern MAX_REQUEST_SIZE_UNLIMITED =
            Pattern.compile("(?m)^\\s*max-request-size:\\s*-1\\s*(#.*)?$");
    private static final Pattern MAX_FILE_SIZE_LIMITED =
            Pattern.compile("(?m)^\\s*max-file-size:\\s*100MB\\s*(#.*)?$");
    private static final Pattern MAX_REQUEST_SIZE_LIMITED =
            Pattern.compile("(?m)^\\s*max-request-size:\\s*120MB\\s*(#.*)?$");

    private final Path projectDir = findProjectDir();

    @Test
    void applicationYamlShouldUseFiniteMultipartSizeLimits() throws IOException {
        String content = Files.readString(projectDir.resolve("yudao-server/src/main/resources/application.yaml"));

        assertFalse(MAX_FILE_SIZE_UNLIMITED.matcher(content).find(),
                "application.yaml must not leave spring.servlet.multipart.max-file-size unlimited");
        assertFalse(MAX_REQUEST_SIZE_UNLIMITED.matcher(content).find(),
                "application.yaml must not leave spring.servlet.multipart.max-request-size unlimited");
        assertTrue(MAX_FILE_SIZE_LIMITED.matcher(content).find(),
                "application.yaml must set spring.servlet.multipart.max-file-size to 100MB");
        assertTrue(MAX_REQUEST_SIZE_LIMITED.matcher(content).find(),
                "application.yaml must set spring.servlet.multipart.max-request-size to 120MB");
    }

    private static Path findProjectDir() {
        Path currentDir = Path.of(System.getProperty("user.dir"));
        return "yudao-server".equals(currentDir.getFileName().toString()) ? currentDir.getParent() : currentDir;
    }

}
