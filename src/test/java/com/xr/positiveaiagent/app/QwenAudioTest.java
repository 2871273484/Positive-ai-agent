package com.xr.positiveaiagent.app;


import com.xr.positiveaiagent.config.QwenConfig;
import com.xr.positiveaiagent.domain.request.QwenMultiModalRequest;
import com.xr.positiveaiagent.domain.response.QwenResponse;
import com.xr.positiveaiagent.service.QwenService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 音频处理测试（已禁用 - 本地模型暂不支持多模态）
 * 
 * 本地 Ollama 模型暂不支持音频处理功能。
 * 如需使用音频处理，请考虑：
 * 1. 使用支持音频的云服务（如 DashScope）
 * 2. 等待 Ollama 支持音频模型
 * 3. 使用专门的音频处理服务
 */
@Slf4j
@SpringBootTest
@Disabled("本地模型暂不支持音频处理")
class QwenAudioTest {

    @Resource
    private QwenService qwenService;

    @Resource
    private QwenConfig qwenConfig;

    @Test
    void testAudioProcessing() {
        log.info("音频处理测试已禁用 - 本地模型暂不支持多模态功能");
        
        // 本地模型暂不支持音频处理
        // 如需使用，请配置云服务 API KEY
        
        QwenMultiModalRequest request = QwenMultiModalRequest.builder()
                .model(qwenConfig.getAudioModel())
                .conversationId("test-audio-" + System.currentTimeMillis())
                .textContent("这是一个音频处理测试")
                .systemPrompt("You are a helpful assistant.")
                .type("AUDIO")
                .build();

        QwenResponse response = qwenService.multiModalChat(request);
        
        log.info("响应: {}", response);
        // 本地模型会降级为文本模式处理
    }

    @Test
    void testTextFallback() {
        log.info("测试本地模型的文本降级处理");
        
        // 本地模型会将多模态请求降级为文本处理
        QwenMultiModalRequest request = QwenMultiModalRequest.builder()
                .model(qwenConfig.getTextModel())
                .conversationId("test-text-" + System.currentTimeMillis())
                .textContent("你好，这是一个测试")
                .systemPrompt("You are a helpful assistant.")
                .type("TEXT")
                .build();

        QwenResponse response = qwenService.multiModalChat(request);
        
        log.info("文本响应: {}", response.getContent());
    }
}
