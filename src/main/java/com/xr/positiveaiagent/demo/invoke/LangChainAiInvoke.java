package com.xr.positiveaiagent.demo.invoke;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.model.chat.ChatLanguageModel;

public class LangChainAiInvoke {

    public static void main(String[] args) {
        ChatLanguageModel qwenModel = QwenChatModel.builder()
                .apiKey(TestApiKey.ApiKey)
                .modelName("qwen-plus")
                .build();
        String answer = qwenModel.chat("明天南京浦口区的天气怎么样");
        System.out.println(answer);
    }
}
