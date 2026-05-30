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
    private static final Pattern FORCE_RESPONSE_DISABLED =
            Pattern.compile("(?m)^\\s*force-response:\\s*false\\s*(#.*)?$");
    private static final Pattern FORCE_ENCODING_ENABLED =
            Pattern.compile("(?m)^\\s*force:\\s*true\\s*(#.*)?$");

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

    @Test
    void applicationYamlShouldNotForceUtf8CharsetOntoBinaryResponses() throws IOException {
        String content = Files.readString(projectDir.resolve("yudao-server/src/main/resources/application.yaml"));

        assertFalse(FORCE_ENCODING_ENABLED.matcher(content).find(),
                "application.yaml must not force UTF-8 onto every response because DCC encrypted downloads are binary");
        assertTrue(FORCE_RESPONSE_DISABLED.matcher(content).find(),
                "application.yaml must set server.servlet.encoding.force-response=false for binary download integrity");
    }

    private static Path findProjectDir() {
        Path currentDir = Path.of(System.getProperty("user.dir"));
        return "yudao-server".equals(currentDir.getFileName().toString()) ? currentDir.getParent() : currentDir;
    }

}
