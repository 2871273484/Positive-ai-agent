package com.xr.positiveaiagent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 本地模型配置类
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "qwen")
public class QwenConfig {

    /**
     * 文本模型名称
     */
    private String textModel = "qwen2.5:3b";

    /**
     * 视觉模型名称
     */
    private String visionModel = "qwen2.5:3b";

    /**
     * 视频模型名称
     */
    private String videoModel = "qwen2.5:3b";

    /**
     * 音频模型名称
     */
    private String audioModel = "qwen2.5:3b";

    /**
     * 是否开启流式输出
     */
    private boolean streamOutput = false;

    /**
     * 是否使用联网搜索
     */
    private boolean enableSearch = false;
}
