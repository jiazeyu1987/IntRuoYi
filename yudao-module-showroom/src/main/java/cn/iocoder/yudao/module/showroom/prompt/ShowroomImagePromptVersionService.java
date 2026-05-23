package cn.iocoder.yudao.module.showroom.prompt;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.showroom.dal.dataobject.prompt.ShowroomImagePromptVersionDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.prompt.ShowroomImagePromptVersionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ShowroomImagePromptVersionService {

    public static final String SCENE_PRODUCT_COVER = "PRODUCT_COVER";
    public static final String PLACEHOLDER_PRODUCT_NAME_CN = "product_name_cn";
    public static final String PLACEHOLDER_PRODUCT_NAME_EN = "product_name_en";
    public static final String DEFAULT_PRODUCT_COVER_TEMPLATE = """
            生成一张横向医疗器械产品展示图，用于产品列表卡片缩略图。
            背景：
            极简圆角卡片风格背景，整体为很浅的冰蓝色到白色渐变，四周有轻微柔和蓝色光晕，背景干净、通透、明亮，带高级医疗科技感。不要真实展台，不要桌面，不要道具，不要复杂场景，不要文字。
            主体：
            主体是“{{product_name_cn}}”，英文名参考“{{product_name_en}}”。
            如果该产品属于导丝类，只展示一根指引导丝；如果不是导丝类，只展示一个对应的医疗器械产品主体。完整展示，居中偏上放置，轮廓清晰，质感精致，具有医疗器械产品图风格。若有参考产品图，则以前景产品的真实外形、颜色和结构为准，不要随意改造。
            构图与大小：
            产品大小控制在画面宽度的45%到55%，高度约占画面30%到40%，不要太大，不要贴边，四周保留充足留白，视觉比例接近医疗展厅产品卡片中的缩略图效果。
            风格：
            简洁、克制、现代、专业、柔和打光、轻微悬浮感，高端医疗器械目录图风格。
            避免：
            人物、多个物体、复杂背景、重阴影、夸张反光、文字、logo、水印、产品过大、产品贴边、背景过花。
            约束：
            仅根据“{{product_name_cn}}”对应产品生成单个主体，不要替换为其他产品，不要生成方图，不要输出任何说明文字。
            只进行一次原生图片生成。
            最终只返回一个本地 PNG 绝对路径，不要输出其他内容。
            """.trim();

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*}}");
    private static final Set<String> SUPPORTED_PLACEHOLDER_CODES = Set.of(
            PLACEHOLDER_PRODUCT_NAME_CN,
            PLACEHOLDER_PRODUCT_NAME_EN
    );

    private final ShowroomImagePromptVersionMapper promptVersionMapper;

    public ShowroomImagePromptVersionService(ShowroomImagePromptVersionMapper promptVersionMapper) {
        this.promptVersionMapper = promptVersionMapper;
    }

    public ShowroomImagePromptVersion requireCurrent(String sceneCode) {
        String resolvedSceneCode = requireSupportedSceneCode(sceneCode);
        ShowroomImagePromptVersionDO version = promptVersionMapper.selectLatestBySceneCode(resolvedSceneCode);
        if (version == null) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_NOT_FOUND: current prompt version missing for scene "
                    + resolvedSceneCode);
        }
        return toDomain(version);
    }

    public Long requireCurrentVersionId(String sceneCode) {
        return requireCurrent(sceneCode).id();
    }

    public List<ShowroomImagePromptVersion> history(String sceneCode) {
        String resolvedSceneCode = requireSupportedSceneCode(sceneCode);
        return promptVersionMapper.selectListBySceneCode(resolvedSceneCode).stream()
                .map(this::toDomain)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomImagePromptVersion saveNewVersion(String sceneCode, String templateText, String changeNote) {
        String resolvedSceneCode = requireSupportedSceneCode(sceneCode);
        String normalizedTemplateText = normalizeTemplateText(templateText);
        List<String> placeholderCodes = resolveAndValidatePlaceholderCodes(normalizedTemplateText);
        ShowroomImagePromptVersionDO latest = promptVersionMapper.selectLatestBySceneCode(resolvedSceneCode);
        int nextVersionNo = latest == null ? 1 : latest.getVersionNo() + 1;
        ShowroomImagePromptVersionDO version = ShowroomImagePromptVersionDO.builder()
                .sceneCode(resolvedSceneCode)
                .versionNo(nextVersionNo)
                .templateText(normalizedTemplateText)
                .changeNote(normalizeChangeNote(changeNote))
                .placeholderCodesJson(JsonUtils.toJsonString(placeholderCodes))
                .useCount(0)
                .lastUsedAt(null)
                .build();
        promptVersionMapper.insert(version);
        return toDomain(version);
    }

    public String renderProductCoverPrompt(Long promptVersionId, String productNameCn, String productNameEn) {
        ShowroomImagePromptVersionDO version = requireVersionDO(promptVersionId);
        if (!SCENE_PRODUCT_COVER.equals(version.getSceneCode())) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_SCENE_UNSUPPORTED: prompt version "
                    + promptVersionId + " is not PRODUCT_COVER");
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(normalizePromptTextContent(version.getTemplateText()));
        StringBuffer rendered = new StringBuffer();
        while (matcher.find()) {
            String placeholderCode = matcher.group(1).trim();
            String replacement = switch (placeholderCode) {
                case PLACEHOLDER_PRODUCT_NAME_CN -> requirePlaceholderValue(productNameCn, placeholderCode,
                        "SHOWROOM_COVER_GENERATION_FAILED: product chinese name is required");
                case PLACEHOLDER_PRODUCT_NAME_EN -> requirePlaceholderValue(productNameEn, placeholderCode,
                        "SHOWROOM_COVER_GENERATION_FAILED: product english name is required");
                default -> throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_PLACEHOLDER_UNSUPPORTED: unsupported placeholder "
                        + placeholderCode);
            };
            matcher.appendReplacement(rendered, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(rendered);
        return rendered.toString().trim();
    }

    @Transactional(rollbackFor = Exception.class)
    public void recordUsage(Long promptVersionId) {
        ShowroomImagePromptVersionDO version = requireVersionDO(promptVersionId);
        if (promptVersionMapper.incrementUsage(version.getId(), LocalDateTime.now()) == 0) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_NOT_FOUND: prompt version not found: "
                    + promptVersionId);
        }
    }

    private ShowroomImagePromptVersionDO requireVersionDO(Long promptVersionId) {
        if (promptVersionId == null) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_NOT_FOUND: prompt version id is required");
        }
        ShowroomImagePromptVersionDO version = promptVersionMapper.selectById(promptVersionId);
        if (version == null) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_NOT_FOUND: prompt version not found: "
                    + promptVersionId);
        }
        return version;
    }

    private static String requireSupportedSceneCode(String sceneCode) {
        String normalized = StrUtil.blankToDefault(sceneCode, "").trim();
        if (normalized.isEmpty()) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_SCENE_UNSUPPORTED: scene code is required");
        }
        if (!SCENE_PRODUCT_COVER.equals(normalized)) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_SCENE_UNSUPPORTED: unsupported scene code "
                    + normalized);
        }
        return normalized;
    }

    private static String normalizeTemplateText(String templateText) {
        String normalizedTemplateText = normalizePromptTextContent(StrUtil.nullToEmpty(templateText)).trim();
        if (normalizedTemplateText.isEmpty()) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_TEMPLATE_INVALID: template text is required");
        }
        return normalizedTemplateText;
    }

    private static String normalizeChangeNote(String changeNote) {
        return StrUtil.nullToEmpty(changeNote).trim();
    }

    private static List<String> resolveAndValidatePlaceholderCodes(String templateText) {
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(templateText);
        LinkedHashSet<String> placeholderCodes = new LinkedHashSet<>();
        while (matcher.find()) {
            String placeholderCode = matcher.group(1).trim();
            if (!SUPPORTED_PLACEHOLDER_CODES.contains(placeholderCode)) {
                throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_PLACEHOLDER_UNSUPPORTED: unsupported placeholder "
                        + placeholderCode);
            }
            placeholderCodes.add(placeholderCode);
        }
        if (!placeholderCodes.contains(PLACEHOLDER_PRODUCT_NAME_CN)
                && !placeholderCodes.contains(PLACEHOLDER_PRODUCT_NAME_EN)) {
            throw new IllegalStateException("SHOWROOM_IMAGE_PROMPT_PLACEHOLDER_REQUIRED: prompt must contain "
                    + "{{" + PLACEHOLDER_PRODUCT_NAME_CN + "}} or {{" + PLACEHOLDER_PRODUCT_NAME_EN + "}}");
        }
        return new ArrayList<>(placeholderCodes);
    }

    private static String requirePlaceholderValue(String value, String placeholderCode, String errorMessage) {
        String normalizedValue = StrUtil.nullToEmpty(value).trim();
        if (normalizedValue.isEmpty()) {
            throw new IllegalStateException(errorMessage + " for placeholder " + placeholderCode);
        }
        return normalizedValue;
    }

    private ShowroomImagePromptVersion toDomain(ShowroomImagePromptVersionDO version) {
        return new ShowroomImagePromptVersion(
                version.getId(),
                version.getSceneCode(),
                version.getVersionNo(),
                normalizePromptTextContent(version.getTemplateText()),
                normalizePromptTextContent(version.getChangeNote()),
                parsePlaceholderCodes(version.getPlaceholderCodesJson()),
                Objects.requireNonNullElse(version.getUseCount(), 0),
                version.getCreateTime(),
                version.getCreator(),
                version.getLastUsedAt()
        );
    }

    static String normalizePromptTextContent(String value) {
        if (StrUtil.isBlank(value) || !looksLikeUtf8Mojibake(value)) {
            return value;
        }
        String repaired = new String(value.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        return countHanCharacters(repaired) > countHanCharacters(value) ? repaired : value;
    }

    private static boolean looksLikeUtf8Mojibake(String value) {
        return value.contains("ç")
                || value.contains("æ")
                || value.contains("å")
                || value.contains("ã€")
                || value.contains("ï¼")
                || value.contains("å…")
                || value.contains("äº")
                || value.contains("é£")
                || value.contains("åœ");
    }

    private static int countHanCharacters(String value) {
        if (value == null) {
            return 0;
        }
        int count = 0;
        for (int index = 0; index < value.length(); index++) {
            if (Character.UnicodeScript.of(value.charAt(index)) == Character.UnicodeScript.HAN) {
                count++;
            }
        }
        return count;
    }

    private static List<String> parsePlaceholderCodes(String placeholderCodesJson) {
        if (StrUtil.isBlank(placeholderCodesJson)) {
            return List.of();
        }
        List<String> placeholderCodes = JsonUtils.parseArray(placeholderCodesJson, String.class);
        return placeholderCodes == null ? List.of() : List.copyOf(placeholderCodes);
    }
}
