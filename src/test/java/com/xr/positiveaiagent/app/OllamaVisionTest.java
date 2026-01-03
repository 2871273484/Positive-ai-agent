package com.xr.positiveaiagent.app;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.List;

/**
 * Test Ollama vision model integration
 * Purpose: Find the correct API to use images with qwen3-vl:2b
 */
@Slf4j
@SpringBootTest
public class OllamaVisionTest {

    @Autowired
    @Qualifier("ollamaChatModel")
    private ChatModel chatModel;

    @Test
    public void testTextOnlyMode() {
        log.info("Testing text-only mode with qwen3-vl:2b");

        UserMessage message = new UserMessage("请描述一张猫咪的图片应该包含哪些元素");
        Prompt prompt = new Prompt(List.of(message));

        chatModel.stream(prompt)
                .doOnNext(response -> {
                    String content = response.getResult().getOutput().getText();
                    log.info("Received: {}", content);
                })
                .blockLast();

        log.info("Text-only test completed");
    }

    @Test
    public void testVisionModelWithOllamaApi() throws Exception {
        log.info("Testing vision model with OllamaApi directly");

        // This test explores different ways to pass images to Ollama
        // Reference:
        // https://github.com/ollama/ollama/blob/main/docs/api.md#generate-a-chat-completion

        if (chatModel instanceof OllamaChatModel) {
            OllamaChatModel ollamaChatModel = (OllamaChatModel) chatModel;
            // TODO: Explore OllamaChatModel methods to find image support
            log.info("ChatModel is instance of OllamaChatModel");
            log.info("Available methods: {}", ollamaChatModel.getClass().getMethods());
        }

        log.info("Vision test requires further research of Ollama API");
    }
}
