package cn.iocoder.yudao.module.showroom.narration;

import java.util.Objects;

public record ShowroomGeneratedAudio(Long audioFileId, int audioDurationSeconds) {

    public ShowroomGeneratedAudio {
        Objects.requireNonNull(audioFileId, "audioFileId");
    }

}
