package com.xr.positiveaiagent.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.xr.positiveaiagent.agent.model.AgentState;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 处理工具调用的基础代理类，具体实现了 think 和 act 方法，可以用作创建实例的父类
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Slf4j
public class ToolCallAgent extends ReActAgent {

    private ToolCallbackProvider myToolCallbackProvider;
    private ToolCallback[] allTools;
    private ChatResponse toolCallChatResponse;
    private String lastThinkingContent = "";
    private List<String> pendingToolNames = new ArrayList<>();
    private final ToolCallingManager toolCallingManager;
    private final ChatOptions chatOptions;

    public ToolCallAgent(ToolCallbackProvider myToolCallbackProvider) {
        super();
        this.myToolCallbackProvider = myToolCallbackProvider;
        this.toolCallingManager = ToolCallingManager.builder().build();
        this.chatOptions = DashScopeChatOptions.builder()
                .withInternalToolExecutionEnabled(false)
                .build();
    }

    public ToolCallAgent(ToolCallback[] allTools) {
        super();
        this.allTools = allTools;
        this.toolCallingManager = ToolCallingManager.builder().build();
        this.chatOptions = DashScopeChatOptions.builder()
                .withInternalToolExecutionEnabled(false)
                .build();
    }

    @Override
    public boolean think() {
        if (StrUtil.isNotBlank(getNextStepPrompt())) {
            UserMessage userMessage = new UserMessage(getNextStepPrompt());
            getMessageList().add(userMessage);
        }
        
        List<Message> messageList = getMessageList();
        Prompt prompt = new Prompt(messageList, this.chatOptions);
        try {
            ChatResponse chatResponse = getChatClient().prompt(prompt)
                    .system(getSystemPrompt())
                    .toolCallbacks(myToolCallbackProvider)
                    .call()
                    .chatResponse();
            this.toolCallChatResponse = chatResponse;
            
            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();
            List<AssistantMessage.ToolCall> toolCallList = assistantMessage.getToolCalls();
            String result = assistantMessage.getText();
            
            this.lastThinkingContent = result != null ? result : "";
            
            if (StrUtil.isNotBlank(result)) {
                log.info("AI 思考: {}", result);
            }


                log.info("AI 选择调用 {} 个工具", toolCallList.size());
                pendingToolNames.clear();
                for (AssistantMessage.ToolCall toolCall : toolCallList) {
                    log.info("   - {}: {}", toolCall.name(), toolCall.arguments());
                    pendingToolNames.add(toolCall.name());
                }
                return true;
        } catch (Exception e) {
            log.error("思考过程出错: {}", e.getMessage());
            getMessageList().add(new AssistantMessage("处理时遇到了错误：" + e.getMessage()));
            return false;
        }
    }

    @Override
    public String act() {
        if (!toolCallChatResponse.hasToolCalls()) {
            return "没有工具需要调用";
        }
        
        log.info("========== 开始执行工具调用 ==========");
        
        Prompt prompt = new Prompt(getMessageList(), this.chatOptions);
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, toolCallChatResponse);
        setMessageList(toolExecutionResult.conversationHistory());
        
        Message lastMessage = CollUtil.getLast(toolExecutionResult.conversationHistory());
        log.info("最后一条消息类型: {}", lastMessage.getClass().getSimpleName());
        
        if (!(lastMessage instanceof ToolResponseMessage)) {
            log.warn("最后一条消息不是 ToolResponseMessage");
            return "工具执行结果获取失败";
        }
        
        ToolResponseMessage toolResponseMessage = (ToolResponseMessage) lastMessage;
        List<ToolResponseMessage.ToolResponse> responses = toolResponseMessage.getResponses();
        
        log.info("工具响应数量: {}", responses.size());
        
        boolean terminateToolCalled = responses.stream()
                .anyMatch(response -> response.name().equals("doTerminate"));
        if (terminateToolCalled) {
            setState(AgentState.FINISHED);
        }
        
        StringBuilder sb = new StringBuilder();
        for (ToolResponseMessage.ToolResponse response : responses) {
            String toolName = response.name();
            
            String data = "";
            Object responseData = response.responseData();
            if (responseData != null) {
                if (responseData instanceof String) {
                    data = (String) responseData;
                } else {
                    data = responseData.toString();
                }
            }
            
            if (data.startsWith("\"") && data.endsWith("\"") && data.length() > 2) {
                data = data.substring(1, data.length() - 1);
                data = data.replace("\\n", "\n").replace("\\\"", "\"");
            }
            
            log.info("工具名称: {}", toolName);
            log.info("工具返回数据长度: {}", data.length());
            
            if (toolName.equals("searchImage")) {
                if (data.contains("[IMAGES]")) {
                    sb.append(data);
                } else {
                    sb.append("未找到图片");
                }
            } else if (toolName.equals("webScraping")) {
                // 网页抓取 - 返回完整内容
                sb.append(data);
            } else if (data.contains("[PDF]")) {
                sb.append(data);
            } else if (data.contains("[MD]")) {
                sb.append(data);
            } else if (toolName.equals("doTerminate")) {
                sb.append("任务结束");
            } else if (toolName.equals("searchWeb")) {
                // 网页搜索 - 返回完整内容
                sb.append(data);
            } else {
                // 其他工具 - 返回完整内容
                sb.append(data);
            }
        }
        
        log.info("最终返回结果长度: {}", sb.length());
        log.info("========== 工具调用执行完成 ==========");
        return sb.toString();
    }
    
    public String getPendingToolNamesDisplay() {
        if (pendingToolNames.isEmpty()) {
            return "";
        }
        return pendingToolNames.stream()
                .map(this::getToolDisplayName)
                .collect(Collectors.joining("、"));
    }
    
    private String getToolDisplayName(String toolName) {
        switch (toolName) {
            case "searchImage": return "图片搜索服务";
            case "searchWeb": return "网页搜索服务";
            case "webScraping": return "网页抓取服务";
            case "writeFile": return "文件写入服务";
            case "generatePDF": return "PDF生成服务";
            case "downloadResource": return "资源下载服务";
            case "doTerminate": return "任务终止服务";
            default: return toolName + "服务";
        }
    }
}
