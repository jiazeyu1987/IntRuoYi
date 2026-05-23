package cn.iocoder.yudao.module.showroom.prompt;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.showroom.dal.dataobject.prompt.ShowroomImagePromptVersionDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.prompt.ShowroomImagePromptVersionMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(ShowroomImagePromptVersionService.class)
class ShowroomImagePromptVersionServiceTest extends BaseDbUnitTest {

    @Resource
    private ShowroomImagePromptVersionService service;
    @Resource
    private ShowroomImagePromptVersionMapper mapper;

    @Test
    void saveNewVersionShouldCreateIncrementedCurrentAndHistory() {
        ShowroomImagePromptVersion version1 = service.saveNewVersion(
                ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER,
                "主体是“{{product_name_cn}}”",
                "V1"
        );
        ShowroomImagePromptVersion version2 = service.saveNewVersion(
                ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER,
                "主体是“{{product_name_cn}}”，英文名参考“{{product_name_en}}”",
                "V2"
        );

        ShowroomImagePromptVersion current = service.requireCurrent(
                ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER);
        List<ShowroomImagePromptVersion> history = service.history(
                ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER);

        assertEquals(1, version1.versionNo());
        assertEquals(2, version2.versionNo());
        assertEquals(version2.id(), current.id());
        assertEquals(List.of("product_name_cn", "product_name_en"), current.placeholderCodes());
        assertEquals(2, history.size());
        assertEquals(version2.id(), history.get(0).id());
        assertEquals(version1.id(), history.get(1).id());
    }

    @Test
    void saveNewVersionShouldFailWhenTemplateBlankOrPlaceholderInvalid() {
        IllegalStateException blank = assertThrows(IllegalStateException.class,
                () -> service.saveNewVersion(
                        ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER,
                        "   ",
                        "blank"));
        assertTrue(blank.getMessage().contains("SHOWROOM_IMAGE_PROMPT_TEMPLATE_INVALID"));

        IllegalStateException unsupported = assertThrows(IllegalStateException.class,
                () -> service.saveNewVersion(
                        ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER,
                        "主体是“{{product_name_cn}}”，卖点是“{{core_selling_points}}”",
                        "unsupported"));
        assertTrue(unsupported.getMessage().contains("SHOWROOM_IMAGE_PROMPT_PLACEHOLDER_UNSUPPORTED"));

        IllegalStateException missingRequired = assertThrows(IllegalStateException.class,
                () -> service.saveNewVersion(
                        ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER,
                        "这是一段没有产品名占位符的模板",
                        "missing"));
        assertTrue(missingRequired.getMessage().contains("SHOWROOM_IMAGE_PROMPT_PLACEHOLDER_REQUIRED"));
    }

    @Test
    void renderProductCoverPromptShouldReplacePlaceholdersAndRecordUsage() {
        ShowroomImagePromptVersion version = service.saveNewVersion(
                ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER,
                "主体是“{{product_name_cn}}”，英文名参考“{{product_name_en}}”",
                "render"
        );

        String rendered = service.renderProductCoverPrompt(version.id(), "冠脉导丝", "Coronary Guidewire");
        service.recordUsage(version.id());
        ShowroomImagePromptVersion current = service.requireCurrent(
                ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER);

        assertEquals("主体是“冠脉导丝”，英文名参考“Coronary Guidewire”", rendered);
        assertEquals(1, current.useCount());
        assertTrue(current.lastUsedAt() != null);
    }

    @Test
    void requireCurrentAndHistoryShouldRepairStoredUtf8Mojibake() {
        String correctTemplate = ShowroomImagePromptVersionService.DEFAULT_PRODUCT_COVER_TEMPLATE;
        String mojibakeTemplate = new String(correctTemplate.getBytes(StandardCharsets.UTF_8),
                StandardCharsets.ISO_8859_1);
        mapper.insert(ShowroomImagePromptVersionDO.builder()
                .sceneCode(ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER)
                .versionNo(1)
                .templateText(mojibakeTemplate)
                .changeNote("seed")
                .placeholderCodesJson("[\"product_name_cn\",\"product_name_en\"]")
                .useCount(0)
                .build());

        ShowroomImagePromptVersion current = service.requireCurrent(
                ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER);
        String rendered = service.renderProductCoverPrompt(current.id(), "冠脉导丝", "Coronary Guidewire");

        assertTrue(current.templateText().startsWith("生成一张横向医疗器械产品展示图"));
        assertTrue(rendered.contains("主体是“冠脉导丝”"));
        assertTrue(service.history(ShowroomImagePromptVersionService.SCENE_PRODUCT_COVER).get(0).templateText()
                .contains("最终只返回一个本地 PNG 绝对路径"));
    }
}
