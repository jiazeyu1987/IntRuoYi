package cn.iocoder.yudao.module.ai.controller.admin.tts;

import cn.iocoder.yudao.module.ai.controller.admin.tts.vo.AiTtsGenerateReqVO;
import cn.iocoder.yudao.module.ai.service.tts.AiTtsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台 - AI TTS 测试")
@RestController
@RequestMapping("/ai/tts-test")
public class AiTtsController {

    @Resource
    private AiTtsService aiTtsService;

    @PostMapping("/generate")
    @Operation(summary = "生成 TTS 测试音频")
    @PreAuthorize("@ss.hasPermission('ai:music:query')")
    public ResponseEntity<byte[]> generate(@Valid @RequestBody AiTtsGenerateReqVO reqVO) {
        AiTtsService.AudioPayload payload = aiTtsService.generateSpeech(reqVO.getText(), reqVO.getProvider(), reqVO.getVoice());
        MediaType contentType = payload.contentType() != null ? payload.contentType() : MediaType.parseMediaType("audio/wav");
        return ResponseEntity.ok()
                .contentType(contentType)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(payload.audioBytes());
    }

}
