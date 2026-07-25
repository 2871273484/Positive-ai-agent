package com.xr.positiveaiagent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * DeepSeek 云端模型配置类
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "qwen")
public class QwenConfig {

    /**
     * 文本模型名称
     */
    private String textModel = "deepseek-v4-pro";

    /**
     * 视觉模型名称
     */
    private String visionModel = "deepseek-v4-pro";

    /**
     * 视频模型名称
     */
    private String videoModel = "deepseek-v4-pro";

    /**
     * 音频模型名称
     */
    private String audioModel = "deepseek-v4-pro";

    /**
     * 是否开启流式输出
     */
    private boolean streamOutput = false;

    /**
     * 是否使用联网搜索
     */
    private boolean enableSearch = false;
}
