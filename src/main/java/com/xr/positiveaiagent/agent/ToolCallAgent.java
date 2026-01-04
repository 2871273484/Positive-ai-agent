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

    // 工具回调提供者
    private ToolCallbackProvider myToolCallbackProvider;
    // 工具回调提供者
    private ToolCallback[] allTools;
    // 工具调用结果
    private ChatResponse toolCallChatResponse;
    private String lastThinkingContent = "";
    private List<String> pendingToolNames = new ArrayList<>();
    // 工具调用管理器
    private final ToolCallingManager toolCallingManager;
    //禁用内置的工具调用机制，自己维护上下文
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
        //校验提示词，拼接用户提示词
        if (StrUtil.isNotBlank(getNextStepPrompt())) {
            UserMessage userMessage = new UserMessage(getNextStepPrompt());
            getMessageList().add(userMessage);
        }
        //调用AI大模型，获取工具调用结果
        List<Message> messageList = getMessageList();
        Prompt prompt = new Prompt(messageList, this.chatOptions);
        try {
            ChatResponse chatResponse = getChatClient().prompt(prompt)
                    .system(getSystemPrompt())
                    .toolCallbacks(myToolCallbackProvider)
                    .call()
                    .chatResponse();
            // 解析工具调用结果，记录响应等下Act
            this.toolCallChatResponse = chatResponse;
            //助手消息
            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();
            //获取要调用的工具列表
            List<AssistantMessage.ToolCall> toolCallList = assistantMessage.getToolCalls();
            //  输出提示信息
            String result = assistantMessage.getText();

            log.info(getName() + "的思考: " + result);
            log.info(getName() + "选择了 " + toolCallList.size() + " 个工具来使用");
            String toolCallInfo = toolCallList.stream()
                    .map(toolCall -> String.format("工具名称：%s，参数：%s",
                            toolCall.name(),
                            toolCall.arguments())
                    )
                    .collect(Collectors.joining("\n"));
            log.info(toolCallInfo);
            if (toolCallList.isEmpty()) {
                // 只有不调用工具时，才记录助手消息
                getMessageList().add(assistantMessage);
                return false;
            } else {
                // 需要调用工具时，无需记录助手消息，因为调用工具时会自动记录
                return true;
            }
        } catch (Exception e) {
            log.error(getName() + "的思考过程遇到了问题: " + e.getMessage());
            getMessageList().add(
                    new AssistantMessage("处理时遇到错误: " + e.getMessage()));
            return false;
        }
    }

    @Override
    public String act() {
        if (!toolCallChatResponse.hasToolCalls()) {
            return "没有工具需要调用";
        }
        log.info("========== 开始执行工具调用 ==========");
        // 执行工具调用
        Prompt prompt = new Prompt(getMessageList(), this.chatOptions);
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, toolCallChatResponse);
        log.info("工具执行结果: {}", toolExecutionResult);
        // 记录消息上下文，conversationHistory 已经包含了助手消息和工具调用返回的结果
        setMessageList(toolExecutionResult.conversationHistory());
        // 获取工具调用最后一条消息（最新消息）
        Message lastMessage = CollUtil.getLast(toolExecutionResult.conversationHistory());
        ToolResponseMessage toolResponseMessage = (ToolResponseMessage) lastMessage;
        List<ToolResponseMessage.ToolResponse> responses = toolResponseMessage.getResponses();
        // 处理工具调用结果
        String results = responses.stream()
                .map(response -> "工具 " + response.name() + " 执行完成！结果: " + response.responseData())
                .collect(Collectors.joining("\n"));
        log.info(results);
        // 判断是否调用了 doTerminate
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
            case "searchImage":
                return "图片搜索服务";
            case "searchWeb":
                return "网页搜索服务";
            case "webScraping":
                return "网页抓取服务";
            case "writeFile":
                return "文件写入服务";
            case "generatePDF":
                return "PDF生成服务";
            case "downloadResource":
                return "资源下载服务";
            case "doTerminate":
                return "任务终止服务";
            default:
                return toolName + "服务";
        }
    }
}
