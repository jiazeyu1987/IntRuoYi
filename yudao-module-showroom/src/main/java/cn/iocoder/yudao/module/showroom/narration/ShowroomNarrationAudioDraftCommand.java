package cn.iocoder.yudao.module.showroom.narration;

import java.util.Objects;

public record ShowroomNarrationAudioDraftCommand(Long narrationVersionId,
                                                 Long audioFileId,
                                                 int audioDurationSeconds) {

    public ShowroomNarrationAudioDraftCommand {
        Objects.requireNonNull(narrationVersionId, "narrationVersionId");
        Objects.requireNonNull(audioFileId, "audioFileId");
    }

}
