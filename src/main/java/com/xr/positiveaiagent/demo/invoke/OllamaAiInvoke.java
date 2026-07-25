package com.xr.positiveaiagent.demo.invoke;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.CommandLineRunner;

/**
 * Spring AI 框架调用 AI 大模型（DeepSeek）
 */
// @Component
public class OllamaAiInvoke implements CommandLineRunner {
    @Resource
    private ChatModel deepSeekChatModel;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("DeepSeek 调用: " +
                deepSeekChatModel.call(new Prompt("你好"))
                        .getResult()
                        .getOutput()
                        .getText());
    }
}
