package cn.iocoder.yudao.module.showroom.cover;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.ai.enums.model.AiPlatformEnum;
import cn.iocoder.yudao.module.ai.framework.ai.core.model.AiModelFactory;
import cn.iocoder.yudao.module.ai.framework.ai.core.model.siliconflow.SiliconFlowImageOptions;
import cn.iocoder.yudao.module.infra.api.file.FileApi;
import org.springframework.ai.image.Image;
import org.springframework.ai.image.ImageGeneration;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.Map;

/**
 * 展厅产品 AI 封面生成服务。
 */
@Service
public class ShowroomProductCoverImageService {

    private static final String ERROR_CODE = "SHOWROOM_COVER_GENERATION_FAILED";
    private static final String IMAGE_DIRECTORY = "showroom/product/cover";
    private static final String IMAGE_TYPE = "image/png";

    private final AiModelFactory aiModelFactory;
    private final FileApi fileApi;
    private final YudaoAiProperties yudaoAiProperties;

    public ShowroomProductCoverImageService(AiModelFactory aiModelFactory, FileApi fileApi,
                                            YudaoAiProperties yudaoAiProperties) {
        this.aiModelFactory = aiModelFactory;
        this.fileApi = fileApi;
        this.yudaoAiProperties = yudaoAiProperties;
    }

    public String generateCoverImage(String productCode, String nameCn, String nameEn, Map<String, String> fields) {
        if (StrUtil.isBlank(productCode)) {
            throw new IllegalStateException(ERROR_CODE + ": product code is required");
        }
        if (StrUtil.isBlank(nameCn)) {
            throw new IllegalStateException(ERROR_CODE + ": product chinese name is required");
        }
        if (StrUtil.isBlank(nameEn)) {
            throw new IllegalStateException(ERROR_CODE + ": product english name is required");
        }
        if (fields == null) {
            throw new IllegalStateException(ERROR_CODE + ": product fields are required");
        }

        String apiKey = resolveApiKey();
        String model = resolveModel();
        ImageModel imageModel = aiModelFactory.getOrCreateImageModel(AiPlatformEnum.SILICON_FLOW, apiKey, null);
        String prompt = buildPrompt(productCode.trim(), nameCn.trim(), nameEn.trim(), fields);
        ImageResponse response = imageModel.call(new ImagePrompt(prompt,
                SiliconFlowImageOptions.builder().model(model).width(1024).height(1024).build()));
        ImageGeneration result = response == null ? null : response.getResult();
        Image output = result == null ? null : result.getOutput();
        if (output == null) {
            throw new IllegalStateException(ERROR_CODE + ": generated product cover is empty");
        }
        byte[] content = resolveImageBytes(output);
        String filePath = fileApi.createFile(content, buildFileName(productCode), IMAGE_DIRECTORY, IMAGE_TYPE);
        if (StrUtil.isBlank(filePath)) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded product cover path is empty");
        }
        return filePath;
    }

    private static byte[] resolveImageBytes(Image output) {
        if (StrUtil.isNotBlank(output.getB64Json())) {
            return Base64.getDecoder().decode(output.getB64Json());
        }
        if (StrUtil.isNotBlank(output.getUrl())) {
            return HttpUtil.downloadBytes(output.getUrl());
        }
        throw new IllegalStateException(ERROR_CODE + ": generated product cover has no image payload");
    }

    private static String buildFileName(String productCode) {
        return "product-" + productCode + "-cover.png";
    }

    private String resolveApiKey() {
        YudaoAiProperties.SiliconFlow siliconFlow = yudaoAiProperties.getSiliconflow();
        if (siliconFlow == null || StrUtil.isBlank(siliconFlow.getApiKey())) {
            throw new IllegalStateException(ERROR_CODE + ": siliconflow api key is required");
        }
        return siliconFlow.getApiKey().trim();
    }

    private String resolveModel() {
        YudaoAiProperties.SiliconFlow siliconFlow = yudaoAiProperties.getSiliconflow();
        if (siliconFlow == null || StrUtil.isBlank(siliconFlow.getImageModel())) {
            throw new IllegalStateException(ERROR_CODE + ": siliconflow image model is required");
        }
        return siliconFlow.getImageModel().trim();
    }

    private static String buildPrompt(String productCode, String nameCn, String nameEn, Map<String, String> fields) {
        StringBuilder builder = new StringBuilder();
        builder.append("""
                你是一名医疗器械展厅封面图生成助手。
                任务：根据用户提供的真实产品资料，生成一张用于企业展厅后台的产品封面图。
                约束：
                1. 只能依据给定资料抽取视觉主题，不得编造注册证编号、疗效参数、具体尺寸或未提供的技术细节
                2. 画面不包含任何文字、字母、Logo、水印、商标、UI控件或说明块
                3. 画面风格为专业、干净、医疗器械展厅封面，高级感，突出单一产品主题
                4. 如果资料不足以确定真实器械外观，则生成概念化医疗器械封面主视觉，不要伪造可识别的精密结构
                5. 返回一张正方形高清图片
                产品资料：
                """);
        appendLine(builder, "产品编码", productCode);
        appendLine(builder, "中文名称", nameCn);
        appendLine(builder, "英文名称", nameEn);
        appendLine(builder, "所属公司", normalizeCompany(fields.get("owner_company_id")));
        appendLine(builder, "产品归属/类型", normalizeProductOwnerType(fields.get("product_owner_type")));
        appendLine(builder, "生命周期", normalizeLifecycleStage(fields.get("lifecycle_stage")));
        appendLine(builder, "目标市场", fields.get("target_market"));
        appendLine(builder, "管线布局", fields.get("pipeline_layout"));
        appendLine(builder, "适应症", fields.get("indication_content"));
        appendLine(builder, "核心卖点", fields.get("core_selling_points"));
        appendLine(builder, "型号规格", fields.get("model_specification"));
        appendLine(builder, "注册证", fields.get("registration_certificate"));
        appendLine(builder, "临床效果", fields.get("clinical_effect"));
        appendLine(builder, "FIM状态", fields.get("fim_status"));
        builder.append("""
                
                输出要求：
                - 只生成封面主视觉，不要附加标题文字
                - 不要拼贴多图，不要信息图，不要说明性排版
                - 画面适合展厅产品详情封面使用
                """);
        return builder.toString().trim();
    }

    private static void appendLine(StringBuilder builder, String label, String value) {
        if (StrUtil.isBlank(value)) {
            return;
        }
        builder.append(label).append('：').append(value.trim()).append('\n');
    }

    private static String normalizeCompany(String value) {
        return StrUtil.blankToDefault(value, "");
    }

    private static String normalizeProductOwnerType(String value) {
        if ("YINGTAI".equalsIgnoreCase(value)) {
            return "瑛泰医疗";
        }
        if ("SUBSIDIARY".equalsIgnoreCase(value)) {
            return "瑛泰医疗子公司";
        }
        return StrUtil.blankToDefault(value, "");
    }

    private static String normalizeLifecycleStage(String value) {
        if ("REGISTERED".equalsIgnoreCase(value)) {
            return "已注册";
        }
        if ("R_AND_D".equalsIgnoreCase(value)) {
            return "研发中";
        }
        return StrUtil.blankToDefault(value, "");
    }
}
