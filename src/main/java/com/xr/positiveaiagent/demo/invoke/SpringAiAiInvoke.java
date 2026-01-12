package com.xr.positiveaiagent.demo.invoke;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.CommandLineRunner;

//@Component
public class SpringAiAiInvoke implements CommandLineRunner {

    @Resource
    private ChatModel chatModel;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("Spring AI 调用本地模型: " + chatModel.call(new Prompt("你好")).getResult().getOutput().getText());
    }
    }

