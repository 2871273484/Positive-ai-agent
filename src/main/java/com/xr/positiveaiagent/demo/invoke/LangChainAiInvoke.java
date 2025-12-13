package com.xr.positiveaiagent.demo.invoke;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.model.chat.ChatLanguageModel;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LangChainAiInvoke {

    // 2. 实例变量，通过@Value注入配置值
    @Value("${spring.ai.dashscope.api-key}")
    private String dashScopeApiKey;

    // 3. 静态变量，用于在静态方法中访问注入的api-key
    private static String STATIC_API_KEY;

    // 4. Spring Bean初始化后，将实例变量赋值给静态变量（@PostConstruct保证注入完成后执行）
    @PostConstruct
    public void initApiKey() {
        STATIC_API_KEY = this.dashScopeApiKey;
    }
    public void langChainAiInvoke() {
        ChatLanguageModel qwenModel = QwenChatModel.builder()
                .apiKey(STATIC_API_KEY)
                .modelName("qwen-plus")
                .build();
        String answer = qwenModel.chat("明天南京浦口区的天气怎么样");
        System.out.println(answer);
    }
}
