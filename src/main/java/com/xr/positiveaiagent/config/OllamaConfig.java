package com.xr.positiveaiagent.config;

import org.springframework.context.annotation.Configuration;

/**
 * DeepSeek 云端模型配置
 *
 * Spring AI DeepSeek 会根据 application-local.yml 自动创建 ChatModel Bean，
 * 无需手动配置。参考配置：
 *
 * spring:
 *   ai:
 *     model:
 *       chat: deepseek
 *     deepseek:
 *       api-key: ${DEEPSEEK_API_KEY}
 *       chat:
 *         options:
 *           model: deepseek-v4-pro
 *           temperature: 0.7
 */
@Configuration
public class OllamaConfig {
    // Spring AI DeepSeek Starter 会自动配置 ChatModel（bean: deepSeekChatModel）
}
