package com.xr.positiveaiagent.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.xr.positiveaiagent.agent.model.AgentState;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 工具调用代理，实现think和act方法处理工具调用
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Slf4j
public class ToolCallAgent extends ReActAgent {

    private final ToolCallback[] availableTools;
    private final ToolCallingManager toolCallingManager;
    private final ChatOptions chatOptions;
    private ChatResponse toolCallChatResponse;
    
    // 跟踪连续无工具调用的次数
    private int consecutiveNoToolCalls = 0;
    private static final int MAX_NO_TOOL_CALLS = 3;

    public ToolCallAgent(ToolCallback[] availableTools) {
        super();
        this.availableTools = availableTools;
        this.toolCallingManager = ToolCallingManager.builder().build();
        // 禁用 Spring AI 内置工具调用，自行管理（DeepSeek 默认也不内置执行）
        this.chatOptions = DeepSeekChatOptions.builder()
                .internalToolExecutionEnabled(false)
                .build();
    }

    /**
     * 思考阶段：分析当前状态并确定要调用的工具
     */
    @Override
    public boolean think() {
        // 添加下一步提示词
        if (StrUtil.isNotBlank(getNextStepPrompt())) {
            getMessageList().add(new UserMessage(getNextStepPrompt()));
        }

        // 调用AI获取工具选择
        try {
            Prompt prompt = new Prompt(getMessageList(), this.chatOptions);
            ChatResponse chatResponse = getChatClient().prompt(prompt)
                    .system(getSystemPrompt())
                    .toolCallbacks(availableTools)
                    .call()
                    .chatResponse();

            this.toolCallChatResponse = chatResponse;

            // 解析响应
            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();
            List<AssistantMessage.ToolCall> toolCallList = assistantMessage.getToolCalls();

            // 记录选择
            String result = assistantMessage.getText();
            log.info("{}的思考: {}", getName(), result);
            log.info("{}选择了{}个工具", getName(), toolCallList.size());

            if (toolCallList.size() > 0) {
                // 重置计数器
                consecutiveNoToolCalls = 0;
                
                String toolCallInfo = toolCallList.stream()
                        .map(tc -> String.format("工具: %s, 参数: %s", tc.name(), tc.arguments()))
                        .collect(Collectors.joining("\n"));
                log.info(toolCallInfo);
                
                // 强制限制：每次只能调用一个工具
                if (toolCallList.size() > 1) {
                    log.warn("AI 尝试调用 {} 个工具，已限制为只调用第一个工具: {}", 
                        toolCallList.size(), toolCallList.get(0).name());
                    
                    // 只保留第一个工具调用
                    AssistantMessage.ToolCall firstToolCall = toolCallList.get(0);
                    AssistantMessage limitedMessage = new AssistantMessage(
                        assistantMessage.getText()// 只保留第一个工具调用
                    );
                    
                    // 创建新的 ChatResponse，只包含第一个工具调用
                    ChatResponse limitedResponse = new ChatResponse(
                        List.of(new org.springframework.ai.chat.model.Generation(limitedMessage)),
                        chatResponse.getMetadata()
                    );
                    
                    this.toolCallChatResponse = limitedResponse;
                }
            }

            // 没有工具调用时记录助手消息
            if (toolCallList.isEmpty()) {
                consecutiveNoToolCalls++;
                log.warn("{}连续{}次未选择工具 (最大允许{}次)", getName(), consecutiveNoToolCalls, MAX_NO_TOOL_CALLS);
                
                // 如果连续3次没有选择工具，强制终止
                if (consecutiveNoToolCalls >= MAX_NO_TOOL_CALLS) {
                    log.error("{}连续{}次声称要调用工具但未选择任何工具，强制终止任务", getName(), MAX_NO_TOOL_CALLS);
                    setState(AgentState.FINISHED);
                    getMessageList().add(new AssistantMessage("任务终止：检测到连续" + MAX_NO_TOOL_CALLS + "次无效的工具选择"));
                    return false;
                }
                
                getMessageList().add(assistantMessage);
                return false;
            }

            return true;
        } catch (Exception e) {
            log.error("{}思考过程错误: {}", getName(), e.getMessage());
            getMessageList().add(new AssistantMessage("处理错误: " + e.getMessage()));
            return false;
        }
    }

    /**
     * 行动阶段：执行选定的工具
     */
    @Override
    public String act() {
        if (!toolCallChatResponse.hasToolCalls()) {
            return "没有工具需要调用";
        }

        // 执行工具调用
        Prompt prompt = new Prompt(getMessageList(), this.chatOptions);
        ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, toolCallChatResponse);

        // 更新消息上下文
        setMessageList(result.conversationHistory());
        ToolResponseMessage response = (ToolResponseMessage) CollUtil.getLast(result.conversationHistory());

        // 记录 token 使用情况
        if (toolCallChatResponse != null && toolCallChatResponse.getMetadata() != null && toolCallChatResponse.getMetadata().getUsage() != null) {
            var usage = toolCallChatResponse.getMetadata().getUsage();
            log.info("【{} Token使用】输入tokens: {}, 输出tokens: {}, 总tokens: {}", 
                getName(), usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
        }

        // 检查是否调用了终止工具
        boolean terminated = response.getResponses().stream()
                .anyMatch(r -> r.name().equals("doTerminate"));
        if (terminated) {
            setState(AgentState.FINISHED);
        }

        // 格式化结果
        String results = response.getResponses().stream()
                .map(r -> "工具[" + r.name() + "]结果: " + r.responseData())
                .collect(Collectors.joining("\n"));
        log.info(results);

        return results;
    }
}
