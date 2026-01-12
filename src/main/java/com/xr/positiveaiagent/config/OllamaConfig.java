package com.xr.positiveaiagent.config;

import org.springframework.context.annotation.Configuration;

/**
 * Ollama 本地模型配置
 * 
 * Spring AI Ollama 会自动根据 application.yml 中的配置创建 ChatModel 和 EmbeddingModel Bean
 * 无需手动配置，只需确保配置文件中有以下配置：
 * 
 * spring:
 *   ai:
 *     ollama:
 *       base-url: http://localhost:11434
 *       chat:
 *         model: qwen2.5:3b
 *         options:
 *           temperature: 0.7
 *           num-ctx: 8192
 *       embedding:
 *         model: qwen2.5:3b
 */
@Configuration
public class OllamaConfig {
    // Spring AI Ollama Starter 会自动配置 ChatModel 和 EmbeddingModel
    // 无需手动创建 Bean
}
