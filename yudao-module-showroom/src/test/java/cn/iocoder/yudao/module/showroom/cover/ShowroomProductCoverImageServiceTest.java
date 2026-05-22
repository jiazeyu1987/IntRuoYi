package cn.iocoder.yudao.module.showroom.cover;

import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShowroomProductCoverImageServiceTest {

    private static final byte[] ONE_PIXEL_PNG_BYTES = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAusB9WnXl1QAAAAASUVORK5CYII=");

    @TempDir
    Path tempDir;

    @Test
    void generateCoverImageShouldReturnProxyFileUrlAfterUpload() throws Exception {
        FileService fileService = mock(FileService.class);
        YudaoAiProperties properties = mock(YudaoAiProperties.class);
        ShowroomProductCoverImageService service = new ShowroomProductCoverImageService(fileService, properties);

        Path generatedImage = tempDir.resolve("generated-cover.png");
        Files.write(generatedImage, ONE_PIXEL_PNG_BYTES);
        Path command = writeFakeCodexCommand("fake-codex-cover.cmd", """
                @echo off
                setlocal EnableDelayedExpansion
                > "%~dp0args.txt" echo %*
                set "OUT="
                :parse
                if "%~1"=="" goto afterArgs
                if "%~1"=="-o" (
                  set "OUT=%~2"
                  shift
                )
                if "%~1"=="--output-last-message" (
                  set "OUT=%~2"
                  shift
                )
                shift
                goto parse
                :afterArgs
                if "%OUT%"=="" exit /b 9
                > "%OUT%" echo __IMAGE_PATH__
                exit /b 0
                """.replace("__IMAGE_PATH__", generatedImage.toString()));
        YudaoAiProperties.CodexCli codexCli = new YudaoAiProperties.CodexCli();
        codexCli.setCommand(command.toString());
        codexCli.setModel("gpt-5.4");
        codexCli.setTimeoutMs(5000L);
        codexCli.setWorkingDirectory("D:\\ProjectPackage\\Int\\IntRuoyi\\ruoyi-vue-pro");
        when(properties.getCodexCli()).thenReturn(codexCli);
        when(fileService.createFileAndReturnId(eq(ONE_PIXEL_PNG_BYTES), contains("product-PRODUCT-001-cover"),
                eq("showroom/product/cover"), eq("image/png")))
                .thenReturn(99129L);
        when(fileService.getFile(99129L)).thenReturn(FileDO.builder()
                .id(99129L)
                .configId(29L)
                .path("showroom/product/cover/generated-cover.png")
                .url("http://127.0.0.1:9000/yudao/showroom/product/cover/generated-cover.png")
                .type("image/png")
                .build());

        String result = service.generateCoverImage("PRODUCT-001", "中文封面产品", "Cover Product",
                Map.of("target_market", "中国", "core_selling_points", "术中监测"));

        assertEquals("/admin-api/infra/file/29/get/showroom/product/cover/generated-cover.png", result);
        String args = Files.readString(tempDir.resolve("args.txt"), StandardCharsets.UTF_8);
        assertTrue(args.contains("exec"));
        assertTrue(args.contains("--ephemeral"));
        assertTrue(args.contains("--output-last-message"));
        assertTrue(args.contains("-m gpt-5.4"));
        assertTrue(args.contains("-C D:\\ProjectPackage\\Int\\IntRuoyi\\ruoyi-vue-pro"));
    }

    @Test
    void resolveCodexCommandShouldDefaultToLocalExecutableWhenConfigMissing() throws Exception {
        var method = ShowroomProductCoverImageService.class
                .getDeclaredMethod("resolveCodexCommand", YudaoAiProperties.CodexCli.class);
        method.setAccessible(true);

        String command = (String) method.invoke(null, new Object[]{null});

        String osName = System.getProperty("os.name", "").toLowerCase();
        assertEquals(osName.contains("win") ? "codex.cmd" : "codex", command);
    }

    @Test
    void resolveBatchParallelismShouldDefaultToEightCapLargerValuesAndFailFastOnNonPositiveValue() {
        FileService fileService = mock(FileService.class);
        YudaoAiProperties properties = mock(YudaoAiProperties.class);
        ShowroomProductCoverImageService service = new ShowroomProductCoverImageService(fileService, properties);

        when(properties.getCodexCli()).thenReturn(null);
        assertEquals(8, service.resolveBatchParallelism());

        YudaoAiProperties.CodexCli largerParallelism = new YudaoAiProperties.CodexCli() {
            public Integer getParallelism() {
                return 16;
            }
        };
        when(properties.getCodexCli()).thenReturn(largerParallelism);
        assertEquals(8, service.resolveBatchParallelism());

        YudaoAiProperties.CodexCli codexCli = new YudaoAiProperties.CodexCli() {
            public Integer getParallelism() {
                return 0;
            }
        };
        when(properties.getCodexCli()).thenReturn(codexCli);

        IllegalStateException error = assertThrows(IllegalStateException.class, service::resolveBatchParallelism);
        assertTrue(error.getMessage().contains("parallelism must be greater than 0"));
    }

    @Test
    void buildPromptShouldUseLandscapeGuidewireThumbnailTemplateWhenChineseNameIndicatesGuidewire() throws Exception {
        String prompt = invokeBuildPrompt("PRODUCT-001", "冠脉导丝", "Coronary System",
                Map.of("target_market", "中国", "core_selling_points", "术中监测"));

        assertTrue(prompt.contains("生成一张横向医疗器械产品展示图"));
        assertTrue(prompt.contains("主体是“冠脉导丝”"));
        assertTrue(prompt.contains("画面中只有一根指引导丝"));
        assertTrue(prompt.contains("产品大小控制在画面宽度的45%到55%"));
        assertTrue(prompt.contains("只进行一次原生图片生成"));
        assertTrue(prompt.contains("最终只返回一个本地 PNG 绝对路径"));
        assertFalse(prompt.contains("Product code"));
        assertFalse(prompt.contains("Registration certificate"));
    }

    @Test
    void buildPromptShouldUseLandscapeGuidewireThumbnailTemplateWhenEnglishNameIndicatesGuidewire() throws Exception {
        String prompt = invokeBuildPrompt("PRODUCT-002", "冠脉系统", "Coronary Guidewire",
                Map.of("target_market", "中国", "core_selling_points", "术中监测"));

        assertTrue(prompt.contains("主体是“冠脉系统”"));
        assertTrue(prompt.contains("画面中只有一根指引导丝"));
        assertFalse(prompt.contains("主体是“Coronary Guidewire”"));
    }

    @Test
    void buildPromptShouldUseLandscapeGenericMedicalDeviceTemplateForNonGuidewireProducts() throws Exception {
        String prompt = invokeBuildPrompt("PRODUCT-003", "支撑导管(支持导管)", "Support Catheter",
                Map.of("target_market", "中国", "core_selling_points", "术中监测"));

        assertTrue(prompt.contains("生成一张横向医疗器械产品展示图"));
        assertTrue(prompt.contains("主体是“支撑导管(支持导管)”"));
        assertTrue(prompt.contains("画面中只有一个对应的医疗器械产品主体"));
        assertFalse(prompt.contains("指引导丝"));
        assertFalse(prompt.contains("Target market"));
    }

    @Test
    void generateCoverImageShouldFailFastWhenCodexCliReturnsMissingFile() throws Exception {
        FileService fileService = mock(FileService.class);
        YudaoAiProperties properties = mock(YudaoAiProperties.class);
        ShowroomProductCoverImageService service = new ShowroomProductCoverImageService(fileService, properties);

        Path command = writeFakeCodexCommand("fake-codex-missing.cmd", """
                @echo off
                setlocal EnableDelayedExpansion
                set "OUT="
                :parse
                if "%~1"=="" goto afterArgs
                if "%~1"=="-o" (
                  set "OUT=%~2"
                  shift
                )
                if "%~1"=="--output-last-message" (
                  set "OUT=%~2"
                  shift
                )
                shift
                goto parse
                :afterArgs
                more > nul
                if "%OUT%"=="" exit /b 9
                > "%OUT%" echo __MISSING_PATH__
                exit /b 0
                """.replace("__MISSING_PATH__", tempDir.resolve("missing-cover.png").toString()));
        YudaoAiProperties.CodexCli codexCli = new YudaoAiProperties.CodexCli();
        codexCli.setCommand(command.toString());
        codexCli.setTimeoutMs(5000L);
        when(properties.getCodexCli()).thenReturn(codexCli);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.generateCoverImage("PRODUCT-001", "中文封面产品", "Cover Product", Map.of()));

        assertTrue(error.getMessage().contains("SHOWROOM_COVER_GENERATION_FAILED"));
        assertTrue(error.getMessage().contains("generated product cover file does not exist"));
    }

    @Test
    void generateCoverImageShouldExposeReadableUpstreamErrorWhenOutputMessageIsNotAPath() throws Exception {
        FileService fileService = mock(FileService.class);
        YudaoAiProperties properties = mock(YudaoAiProperties.class);
        ShowroomProductCoverImageService service = new ShowroomProductCoverImageService(fileService, properties);

        Path command = writeFakeCodexCommand("fake-codex-error-text.cmd", """
                @echo off
                setlocal EnableDelayedExpansion
                set "OUT="
                :parse
                if "%~1"=="" goto afterArgs
                if "%~1"=="-o" (
                  set "OUT=%~2"
                  shift
                )
                if "%~1"=="--output-last-message" (
                  set "OUT=%~2"
                  shift
                )
                shift
                goto parse
                :afterArgs
                more > nul
                if "%OUT%"=="" exit /b 9
                > "%OUT%" echo Generation failed: the single native `image_generation` request returned `503 Service temporarily unavailable`
                exit /b 0
                """);
        YudaoAiProperties.CodexCli codexCli = new YudaoAiProperties.CodexCli();
        codexCli.setCommand(command.toString());
        codexCli.setTimeoutMs(5000L);
        when(properties.getCodexCli()).thenReturn(codexCli);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.generateCoverImage("PRODUCT-503", "503封面产品", "Cover Error Product", Map.of()));

        assertTrue(error.getMessage().contains(
                "Generation failed: the single native `image_generation` request returned `503 Service temporarily unavailable`"));
        assertFalse(error.getMessage().contains("Illegal char"));
    }

    private Path writeFakeCodexCommand(String fileName, String scriptBody) throws IOException {
        Path command = tempDir.resolve(fileName);
        Files.writeString(command, scriptBody, StandardCharsets.UTF_8);
        return command;
    }

    private static String invokeBuildPrompt(String productCode, String nameCn, String nameEn,
                                            Map<String, String> fields) throws Exception {
        var method = ShowroomProductCoverImageService.class.getDeclaredMethod("buildPrompt",
                String.class, String.class, String.class, Map.class);
        method.setAccessible(true);
        return (String) method.invoke(null, productCode, nameCn, nameEn, fields);
    }
}
