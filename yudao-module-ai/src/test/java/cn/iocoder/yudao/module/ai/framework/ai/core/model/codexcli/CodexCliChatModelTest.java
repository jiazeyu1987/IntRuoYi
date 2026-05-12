package cn.iocoder.yudao.module.ai.framework.ai.core.model.codexcli;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CodexCliChatModelTest {

    @Test
    void buildPromptTextShouldIncludeAllMessageRoles() {
        Prompt prompt = new Prompt(List.of(
                new SystemMessage("system instruction"),
                new UserMessage("latest user request"),
                new AssistantMessage("previous answer")
        ));

        String promptText = CodexCliChatModel.buildPromptText(prompt);

        assertTrue(promptText.contains("SYSTEM:"));
        assertTrue(promptText.contains("USER:"));
        assertTrue(promptText.contains("ASSISTANT:"));
        assertTrue(promptText.contains("system instruction"));
        assertTrue(promptText.contains("latest user request"));
        assertTrue(promptText.contains("previous answer"));
    }

}
