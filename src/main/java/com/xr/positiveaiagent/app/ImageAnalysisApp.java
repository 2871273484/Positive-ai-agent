package com.xr.positiveaiagent.app;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeType;
import reactor.core.publisher.Flux;

import java.util.Base64;
import java.util.List;

/**
 * Image Analysis Application
 * Uses Ollama's qwen3-vl:2b vision model for image recognition
 */
@Component
@Slf4j
public class ImageAnalysisApp {

    private final ChatModel visionChatModel;
    private final String visionModelName = "qwen3-vl:2b";

    private static final String SYSTEM_PROMPT = "你是一位专业的图像分析专家，能够准确识别和分析图片内容。\n\n" +
            "请按照以下结构进行分析：\n\n" +
            "这是**[图片类型]**，主要展示**[平台/产品名称]**的网页内容，聚焦于[核心主题]\u3002\n\n" +
            "## 1.核心板块\n\n" +
            "针对图片中的主要区域进行分析：\n\n" +
            "- **[板块名称A]**：[详细描述该区域内容、功能、显示的信息]\n" +
            "- **[板块名称B]**：[详细描述该区域内容、功能、显示的信息]\n" +
            "- **[板块名称C]**：[详细描述该区域内容、功能、显示的信息]\n" +
            "- **[其他重要区域]**：[补充说明]\n\n" +
            "## 2.平台定位与用途\n\n" +
            "[描述平台的主要功能、服务对象、使用场景、价值定位，简明扰要]\u3002\n\n" +
            "## 3.界面特征\n\n" +
            "[分析布局结构、设计风格、信息层次、视觉表现等特点]\u3002\n\n" +
            "## 4.文字识别与转写\n\n" +
            "如果图片中有清晰的文字内容，请按位置列出：\n\n" +
            "- **[位置/区域]**：[文字内容]\n" +
            "- **[位置/区域]**：[文字内容]\n\n" +
            "## 5.总结\n\n" +
            "[综合评价图片所展示的内容，包括特色亮点、设计优势、整体印象]\u3002\n\n" +
            "\u8981求：\n" +
            "1. 使用 Markdown 格式，保持结构清晰\n" +
            "2. 语言简洁专业，避免空洞描述\n" +
            "3. 重点关注可见的内容和功能\n" +
            "4. 不需要添加任何额外的标题或装饰\n" +
            "5. 按照上述格式输出，使用标准 Markdown 语法";

    /**
     * Initialize with Ollama chat model
     * Uses auto-configured chatModel from Spring AI
     * 
     * @param visionChatModel Ollama chat model from Spring AI autoconfiguration
     */
    public ImageAnalysisApp(@Qualifier("ollamaChatModel") ChatModel visionChatModel) {
        this.visionChatModel = visionChatModel;
        log.info("ImageAnalysisApp initialized with Ollama model");
    }

    /**
     * Analyze image with streaming response
     * 
     * @param imageBytes Image data in bytes
     * @param userPrompt User's analysis request
     * @param mimeType   Image MIME type (e.g., "image/jpeg", "image/png")
     * @return Flux stream of analysis result
     */
    public Flux<String> analyzeImageStream(byte[] imageBytes, String userPrompt, String mimeType) {
        try {
            log.info("Starting image analysis, prompt: {}, image size: {} bytes, type: {}",
                    userPrompt, imageBytes.length, mimeType);

            // Create ByteArrayResource from image bytes
            ByteArrayResource imageResource = new ByteArrayResource(imageBytes);

            // Parse MIME type
            MimeType mediaMimeType = MimeType.valueOf(mimeType);

            // Build user message with image and prompt
            String fullPrompt = SYSTEM_PROMPT + "\n\n" + userPrompt;

            // Create media object with image
            Media imageMedia = new Media(mediaMimeType, imageResource);

            // Build user message with text and image using builder
            UserMessage userMessage = UserMessage.builder()
                    .text(fullPrompt)
                    .media(imageMedia)
                    .build();

            // For Ollama, specify vision model in the prompt
            // Create a simple map with model parameter
            ChatOptions options = ChatOptions.builder()
                    .model(visionModelName)
                    .build();

            Prompt prompt = new Prompt(List.of(userMessage), options);

            log.info("Calling vision model ({}) with image and prompt", visionModelName);

            // Call vision model with streaming
            return visionChatModel.stream(prompt)
                    .doOnSubscribe(s -> log.info("Stream subscribed"))
                    .flatMap(response -> {
                        try {
                            if (response == null || response.getResult() == null) {
                                log.debug("Received null response or result");
                                return Flux.empty();
                            }

                            var output = response.getResult().getOutput();
                            if (output == null) {
                                log.debug("Output is null");
                                return Flux.empty();
                            }

                            String content = output.getText();
                            if (content == null || content.isEmpty()) {
                                log.debug("Content is null or empty");
                                return Flux.empty();
                            }

                            log.debug("Got content chunk (length={})", content.length());
                            return Flux.just(content);
                        } catch (Exception e) {
                            log.error("Error processing response: {}", e.getMessage(), e);
                            return Flux.empty();
                        }
                    })
                    .doOnComplete(() -> log.info("Image analysis stream completed"))
                    .doOnError(error -> log.error("Image analysis stream error: {}", error.getMessage(), error))
                    .switchIfEmpty(
                            Flux.just("抱歉，无法生成分析内容。请检查：\n1. Ollama 服务是否运行\n2. qwen3-vl:2b 模型是否已下载\n3. 图片格式是否支持"));

        } catch (Exception e) {
            log.error("Failed to analyze image: {}", e.getMessage(), e);
            return Flux.just("图片分析失败: " + e.getMessage() +
                    "\n\n请确保：\n1. Ollama 服务已启动\n2. 已下载 qwen3-vl:2b 模型 (ollama pull qwen3-vl:2b)");
        }
    }

    /**
     * Analyze image with synchronous response
     * 
     * @param imageBytes Image data in bytes
     * @param userPrompt User's analysis request
     * @param mimeType   Image MIME type
     * @return Analysis result string
     */
    public String analyzeImage(byte[] imageBytes, String userPrompt, String mimeType) {
        try {
            log.info("Starting synchronous image analysis");

            // Convert image to base64
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String imageDataUri = "data:" + mimeType + ";base64," + base64Image;

            // Construct prompt with image
            String promptText = SYSTEM_PROMPT + "\n\n" +
                    "Image: " + imageDataUri + "\n\n" +
                    "用户问题：" + userPrompt;

            UserMessage userMessage = new UserMessage(promptText);
            Prompt prompt = new Prompt(List.of(userMessage));

            String result = visionChatModel.call(prompt)
                    .getResult()
                    .getOutput()
                    .getText();

            log.info("Image analysis completed successfully");
            return result;

        } catch (Exception e) {
            log.error("Failed to analyze image: {}", e.getMessage(), e);
            throw new RuntimeException("图片分析失败: " + e.getMessage());
        }
    }
}
