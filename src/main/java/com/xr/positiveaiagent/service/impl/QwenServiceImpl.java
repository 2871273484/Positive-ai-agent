package com.xr.positiveaiagent.service.impl;

import com.xr.positiveaiagent.config.QwenConfig;
import com.xr.positiveaiagent.domain.request.QwenMultiModalRequest;
import com.xr.positiveaiagent.domain.request.QwenTextRequest;
import com.xr.positiveaiagent.domain.response.QwenResponse;
import com.xr.positiveaiagent.service.QwenService;
import io.reactivex.Flowable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 模型服务实现类 - 使用 DeepSeek 云端模型
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QwenServiceImpl implements QwenService {

    private final QwenConfig qwenConfig;
    @Qualifier("deepSeekChatModel")
    private final ChatModel chatModel; // Spring AI 的 DeepSeek ChatModel

    @Override
    public QwenResponse chat(QwenTextRequest request) {
        try {
            // 构建消息列表
            List<Message> messages = new ArrayList<>();

            // 添加系统消息
            if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
                messages.add(new SystemMessage(request.getSystemPrompt()));
            }

            // 添加历史消息
            if (request.getHistory() != null && !request.getHistory().isEmpty()) {
                for (Map<String, String> historyMsg : request.getHistory()) {
                    String role = historyMsg.get("role");
                    String content = historyMsg.get("content");
                    if ("user".equalsIgnoreCase(role)) {
                        messages.add(new UserMessage(content));
                    } else if ("assistant".equalsIgnoreCase(role)) {
                        messages.add(new AssistantMessage(content));
                    }
                }
            }

            // 添加用户消息
            messages.add(new UserMessage(request.getContent()));

            // 调用模型
            Prompt prompt = new Prompt(messages);
            ChatResponse response = chatModel.call(prompt);

            // 构建响应
            return buildResponse(response, request.getConversationId());
        } catch (Exception e) {
            log.error("调用 DeepSeek 模型出错", e);
            return QwenResponse.builder()
                    .success(false)
                    .statusCode(500)
                    .message("调用 DeepSeek 模型失败: " + e.getMessage())
                    .build();
        }
    }

    @Override
    public Flowable<QwenResponse> streamChat(QwenTextRequest request) {
        try {
            // 构建消息列表
            List<Message> messages = new ArrayList<>();

            // 添加系统消息
            if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
                messages.add(new SystemMessage(request.getSystemPrompt()));
            }

            // 添加历史消息
            if (request.getHistory() != null && !request.getHistory().isEmpty()) {
                for (Map<String, String> historyMsg : request.getHistory()) {
                    String role = historyMsg.get("role");
                    String content = historyMsg.get("content");
                    if ("user".equalsIgnoreCase(role)) {
                        messages.add(new UserMessage(content));
                    } else if ("assistant".equalsIgnoreCase(role)) {
                        messages.add(new AssistantMessage(content));
                    }
                }
            }

            // 添加用户消息
            messages.add(new UserMessage(request.getContent()));

            // 调用流式模型
            Prompt prompt = new Prompt(messages);
            Flux<ChatResponse> responseFlux = chatModel.stream(prompt);

            // 转换为 RxJava Flowable
            return Flowable.fromPublisher(responseFlux)
                    .map(response -> buildResponse(response, request.getConversationId()));
        } catch (Exception e) {
            log.error("调用 DeepSeek 流式接口出错", e);
            return Flowable.error(e);
        }
    }

    @Override
    public QwenResponse multiModalChat(QwenMultiModalRequest request) {
        log.warn("DeepSeek 文本模型暂不支持多模态功能，将使用文本模式处理");
        
        // 将多模态请求转换为文本请求
        QwenTextRequest textRequest = new QwenTextRequest();
        textRequest.setConversationId(request.getConversationId());
        textRequest.setSystemPrompt(request.getSystemPrompt());
        
        // 构建文本内容
        StringBuilder content = new StringBuilder();
        if (request.getTextContent() != null && !request.getTextContent().isEmpty()) {
            content.append(request.getTextContent());
        } else {
            content.append("请分析提供的").append(request.getType()).append("内容");
        }
        
        textRequest.setContent(content.toString());
        
        return chat(textRequest);
    }

    @Override
    public Flowable<QwenResponse> streamMultiModalChat(QwenMultiModalRequest request) {
        log.warn("DeepSeek 文本模型暂不支持多模态流式功能");
        return Flowable.error(new UnsupportedOperationException("DeepSeek 文本模型暂不支持多模态流式功能"));
    }

    /**
     * 构建响应
     */
    private QwenResponse buildResponse(ChatResponse response, String conversationId) {
        QwenResponse qwenResponse = new QwenResponse();

        // 如果会话ID为空，生成一个新的
        if (conversationId == null || conversationId.isEmpty()) {
            conversationId = UUID.randomUUID().toString();
        }

        qwenResponse.setConversationId(conversationId);
        qwenResponse.setSuccess(true);
        qwenResponse.setStatusCode(200);

        // 设置内容
        if (response.getResult() != null && response.getResult().getOutput() != null) {
            qwenResponse.setContent(response.getResult().getOutput().getText());
        }

        // 设置用量信息
        if (response.getMetadata() != null && response.getMetadata().getUsage() != null) {
            QwenResponse.Usage usage = new QwenResponse.Usage();
            usage.setInputTokens(response.getMetadata().getUsage().getPromptTokens().intValue());
            usage.setOutputTokens(response.getMetadata().getUsage().getCompletionTokens().intValue());
            usage.setTotalTokens(response.getMetadata().getUsage().getTotalTokens().intValue());
            qwenResponse.setUsage(usage);
        }

        return qwenResponse;
    }
}
