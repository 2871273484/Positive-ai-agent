package com.xr.positiveaiagent.controller;

import com.xr.positiveaiagent.app.ImageAnalysisApp;
import com.xr.positiveaiagent.common.BaseResponse;
import com.xr.positiveaiagent.common.ResultUtils;
import com.xr.positiveaiagent.exception.BusinessException;
import com.xr.positiveaiagent.exception.ErrorCode;
import com.xr.positiveaiagent.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * Image Analysis Controller
 * Provides endpoints for image upload and analysis using Ollama vision model
 */
@RestController
@RequestMapping("/ai/image-analysis")
@Tag(name = "Image Analysis", description = "图片分析相关接口")
@Slf4j
public class ImageAnalysisController {

    @Resource
    private UserService userService;

    @Resource
    private ImageAnalysisApp imageAnalysisApp;

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final String[] ALLOWED_CONTENT_TYPES = {
            "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
    };

    /**
     * Upload image and get analysis result via SSE streaming
     * 
     * @param image   Image file
     * @param prompt  User prompt for analysis (optional)
     * @param request HTTP request
     * @return SseEmitter for streaming response
     */
    @PostMapping(value = "/analyze/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "图片分析（SSE流式返回）", description = "上传图片并通过SSE实时返回分析结果")
    public SseEmitter analyzeImageSSE(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "prompt", defaultValue = "请详细分析这张图片的内容") String prompt,
            HttpServletRequest request) {

        // Verify user login
        userService.getLoginUser(request);

        // Validate image file
        validateImageFile(image);

        // Create SseEmitter with 5 minutes timeout (vision models need more time)
        SseEmitter emitter = new SseEmitter(300000L);

        try {
            byte[] imageBytes = image.getBytes();
            String contentType = image.getContentType();

            log.info("Received image analysis request, size: {} bytes, type: {}, prompt: {}",
                    imageBytes.length, contentType, prompt);

            // Subscribe to the analysis stream
            imageAnalysisApp.analyzeImageStream(imageBytes, prompt, contentType)
                    .subscribe(
                            // On each chunk
                            chunk -> {
                                try {
                                    log.info("Sending SSE chunk: {}", chunk);
                                    emitter.send(SseEmitter.event()
                                            .data(chunk)
                                            .build());
                                } catch (IOException e) {
                                    log.error("Failed to send SSE chunk: {}", e.getMessage());
                                    emitter.completeWithError(e);
                                }
                            },
                            // On error
                            error -> {
                                log.error("Image analysis stream error: {}", error.getMessage(), error);
                                try {
                                    emitter.send(SseEmitter.event()
                                            .data("Error: " + error.getMessage())
                                            .build());
                                } catch (IOException e) {
                                    log.error("Failed to send error message", e);
                                }
                                emitter.completeWithError(error);
                            },
                            // On complete
                            () -> {
                                log.info("Image analysis stream completed, completing emitter");
                                emitter.complete();
                            });

        } catch (IOException e) {
            log.error("Failed to read image file: {}", e.getMessage(), e);
            emitter.completeWithError(new BusinessException(ErrorCode.SYSTEM_ERROR, "读取图片文件失败"));
        } catch (Exception e) {
            log.error("Image analysis error: {}", e.getMessage(), e);
            emitter.completeWithError(e);
        }

        return emitter;
    }

    /**
     * Upload image and get synchronous analysis result
     * 
     * @param image   Image file
     * @param prompt  User prompt for analysis (optional)
     * @param request HTTP request
     * @return Analysis result
     */
    @PostMapping("/analyze/sync")
    @Operation(summary = "图片分析（同步返回）", description = "上传图片并同步返回完整分析结果")
    public BaseResponse<String> analyzeImageSync(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "prompt", defaultValue = "请详细分析这张图片的内容") String prompt,
            HttpServletRequest request) {

        // Verify user login
        userService.getLoginUser(request);

        // Validate image file
        validateImageFile(image);

        try {
            byte[] imageBytes = image.getBytes();
            String contentType = image.getContentType();

            log.info("Received sync image analysis request, size: {} bytes, type: {}",
                    imageBytes.length, contentType);

            String result = imageAnalysisApp.analyzeImage(imageBytes, prompt, contentType);

            return ResultUtils.success(result);

        } catch (IOException e) {
            log.error("Failed to read image file: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "读取图片文件失败");
        } catch (Exception e) {
            log.error("Image analysis error: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片分析失败: " + e.getMessage());
        }
    }

    /**
     * Validate uploaded image file
     * 
     * @param image Image file to validate
     */
    private void validateImageFile(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请上传图片文件");
        }

        // Check file size
        if (image.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,
                    "图片文件过大，最大支持10MB");
        }

        // Check content type
        String contentType = image.getContentType();
        if (contentType == null || !isAllowedContentType(contentType)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,
                    "不支持的图片格式，仅支持 JPG、PNG、GIF、WEBP 格式");
        }
    }

    /**
     * Check if content type is allowed
     * 
     * @param contentType Content type to check
     * @return true if allowed
     */
    private boolean isAllowedContentType(String contentType) {
        for (String allowed : ALLOWED_CONTENT_TYPES) {
            if (allowed.equalsIgnoreCase(contentType)) {
                return true;
            }
        }
        return false;
    }
}
