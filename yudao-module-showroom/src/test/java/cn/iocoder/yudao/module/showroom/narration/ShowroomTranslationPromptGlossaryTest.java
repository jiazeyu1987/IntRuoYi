package cn.iocoder.yudao.module.showroom.narration;

import cn.iocoder.yudao.module.ai.framework.ai.core.model.codexcli.CodexCliChatModel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ShowroomTranslationPromptGlossaryTest {

    @Test
    void companyTranslationPromptShouldRequireIntMedicalGlossary() {
        CodexCliChatModel chatModel = mock(CodexCliChatModel.class);
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse("int-medical company introduction"));
        ShowroomCompanyNarrationTranslationService service =
                new ShowroomCompanyNarrationTranslationService(chatModel);

        String translated = service.translateZhToEn("瑛泰医疗公司介绍");

        assertEquals("int-medical company introduction", translated);
        Prompt prompt = capturePrompt(chatModel);
        assertPromptContainsGlossaryRule(prompt, "瑛泰医疗公司介绍");
    }

    @Test
    void productTranslationPromptShouldRequireIntMedicalGlossary() {
        CodexCliChatModel chatModel = mock(CodexCliChatModel.class);
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse("int-medical product introduction"));
        ShowroomProductNarrationCodexService service =
                new ShowroomProductNarrationCodexService(chatModel);

        String translated = service.translateZhToEn("瑛泰医疗产品介绍");

        assertEquals("int-medical product introduction", translated);
        Prompt prompt = capturePrompt(chatModel);
        assertPromptContainsGlossaryRule(prompt, "瑛泰医疗产品介绍");
    }

    private static Prompt capturePrompt(CodexCliChatModel chatModel) {
        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel).call(promptCaptor.capture());
        return promptCaptor.getValue();
    }

    private static void assertPromptContainsGlossaryRule(Prompt prompt, String expectedUserText) {
        SystemMessage systemMessage = (SystemMessage) prompt.getInstructions().get(0);
        UserMessage userMessage = (UserMessage) prompt.getInstructions().get(1);

        assertTrue(systemMessage.getText().contains("瑛泰医疗"));
        assertTrue(systemMessage.getText().contains("int-medical"));
        assertTrue(systemMessage.getText().contains("Yingtai Medical"));
        assertEquals(expectedUserText, userMessage.getText());
    }

    private static ChatResponse chatResponse(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
