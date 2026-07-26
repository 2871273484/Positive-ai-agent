package com.xr.positiveaiagent.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.xr.positiveaiagent.agent.model.AgentState;
import com.xr.positiveaiagent.model.entity.User;
import com.xr.positiveaiagent.service.UserTokenUsageService;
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
    /** 无工具调用时，把模型正文回传给前端（用于搜索后的分类总结） */
    private String pendingAssistantText = "";

    /** 登录用户（Token 统计关联 user） */
    private User loginUser;

    /** 会话 ID（关联 chatmemory.conversation_id） */
    private String conversationId;

    /** Token 累计服务（可选注入） */
    private UserTokenUsageService userTokenUsageService;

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
            recordTokenUsage(chatResponse);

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

            // 没有工具调用时记录助手消息（可能是分类总结正文）
            if (toolCallList.isEmpty()) {
                consecutiveNoToolCalls++;
                log.warn("{}连续{}次未选择工具 (最大允许{}次)", getName(), consecutiveNoToolCalls, MAX_NO_TOOL_CALLS);
                this.pendingAssistantText = StrUtil.blankToDefault(result, "");

                if (consecutiveNoToolCalls >= MAX_NO_TOOL_CALLS) {
                    log.error("{}连续{}次声称要调用工具但未选择任何工具，强制终止任务", getName(), MAX_NO_TOOL_CALLS);
                    setState(AgentState.FINISHED);
                    getMessageList().add(new AssistantMessage("任务终止：检测到连续" + MAX_NO_TOOL_CALLS + "次无效的工具选择"));
                    return false;
                }

                getMessageList().add(assistantMessage);
                return false;
            }

            this.pendingAssistantText = "";
            return true;
        } catch (Exception e) {
            log.error("{}思考过程错误: {}", getName(), e.getMessage());
            getMessageList().add(new AssistantMessage("处理错误: " + e.getMessage()));
            return false;
        }
    }

    @Override
    public String step() {
        try {
            boolean shouldAct = think();
            if (!shouldAct) {
                if (StrUtil.isNotBlank(pendingAssistantText)) {
                    String text = pendingAssistantText;
                    pendingAssistantText = "";
                    return text;
                }
                return "思考完成 - 无需行动";
            }
            return act();
        } catch (Exception e) {
            log.error("步骤执行失败", e);
            return "步骤执行失败: " + e.getMessage();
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

        // 推给用户：工具名 + 可见正文（搜索必须带结构化 Markdown，不能只显示调用名）
        String results = response.getResponses().stream()
                .map(r -> {
                    String name = r.name();
                    String data = StrUtil.blankToDefault(r.responseData(), "");
                    if ("firecrawl_search".equals(name)) {
                        String structured = buildStructuredSearchMarkdown(data);
                        // 写入对话历史，便于后续 generatePDF 等工具引用
                        getMessageList().add(new AssistantMessage(structured));
                        return "工具[firecrawl_search]结果:\n" + structured;
                    }
                    if ("doTerminate".equals(name)) {
                        return "工具[doTerminate]结果: 任务完成";
                    }
                    return "工具[" + name + "]结果: " + data;
                })
                .collect(Collectors.joining("\n"));
        log.info("工具执行完成: {}", response.getResponses().stream()
                .map(r -> r.name())
                .collect(Collectors.joining(", ")));

        return results;
    }

    /**
     * 将 Firecrawl JSON 整理成页面可展示的结构化 Markdown（学习路线风格）
     */
    private String buildStructuredSearchMarkdown(String searchJson) {
        String userQuestion = extractLatestUserQuestion();
        String instruct =
                "你是知识整理助手。根据「用户问题」和「搜索结果 JSON」，输出给用户看的结构化 Markdown。\n" +
                "格式必须严格如下（按主题改写，不要死套 Java）：\n\n" +
                "标题行，例如：Java 学习路线 (零基础 -> 高级开发, 2025 最新版)\n\n" +
                "---\n\n" +
                "**阶段 1: 分类名称 (补充说明)**\n" +
                "1. 要点: 细节、细节\n" +
                "2. 要点: 细节\n\n" +
                "---\n\n" +
                "**阶段 2: 分类名称**\n" +
                "1. 要点: 细节\n\n" +
                "要求：\n" +
                "- 2~5 个阶段，每阶段若干编号条目\n" +
                "- 用 --- 分隔阶段\n" +
                "- 不要输出 JSON、不要表格、不要解释你在做什么\n" +
                "- 内容完整可读，综合搜索结果归纳\n\n" +
                "用户问题：\n" + userQuestion + "\n\n" +
                "搜索结果 JSON：\n" + abbreviateText(searchJson, 6000);

        try {
            ChatResponse response = getChatClient().prompt()
                    .user(instruct)
                    .call()
                    .chatResponse();
            recordTokenUsage(response);
            String content = response != null && response.getResult() != null
                    && response.getResult().getOutput() != null
                    ? response.getResult().getOutput().getText()
                    : null;
            if (StrUtil.isNotBlank(content)) {
                return content.trim();
            }
        } catch (Exception e) {
            log.warn("结构化搜索结果生成失败，使用降级列表: {}", e.getMessage());
        }
        return fallbackSearchMarkdown(searchJson, userQuestion);
    }

    private void recordTokenUsage(ChatResponse response) {
        if (userTokenUsageService == null || loginUser == null || response == null
                || response.getMetadata() == null || response.getMetadata().getUsage() == null) {
            return;
        }
        try {
            userTokenUsageService.increaseFromUsage(loginUser, conversationId, response.getMetadata().getUsage());
        } catch (Exception e) {
            log.error("写入 user_token_usage 失败: {}", e.getMessage(), e);
        }
    }

    private String extractLatestUserQuestion() {
        List<?> messages = getMessageList();
        if (messages == null) {
            return "";
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            Object msg = messages.get(i);
            if (msg instanceof UserMessage userMessage) {
                String text = userMessage.getText();
                // 跳过 nextStepPrompt 注入的系统式提示
                if (StrUtil.isNotBlank(text) && !text.contains("【分析】") && !text.contains("现在行动")) {
                    return text.trim();
                }
            }
        }
        return "";
    }

    private String fallbackSearchMarkdown(String searchJson, String userQuestion) {
        StringBuilder sb = new StringBuilder();
        String title = StrUtil.blankToDefault(userQuestion, "搜索结果");
        sb.append(title).append("\n\n---\n\n");
        sb.append("**检索摘要**\n");
        try {
            cn.hutool.json.JSONObject root = cn.hutool.json.JSONUtil.parseObj(searchJson);
            cn.hutool.json.JSONArray web = null;
            cn.hutool.json.JSONObject data = root.getJSONObject("data");
            if (data != null) {
                web = data.getJSONArray("web");
            }
            if (web == null || web.isEmpty()) {
                sb.append("1. 暂无可用结果\n");
                return sb.toString();
            }
            for (int i = 0; i < web.size(); i++) {
                cn.hutool.json.JSONObject item = web.getJSONObject(i);
                String t = item.getStr("title", "无标题");
                String d = item.getStr("description", "");
                sb.append(i + 1).append(". ").append(t);
                if (StrUtil.isNotBlank(d)) {
                    sb.append(": ").append(d);
                }
                sb.append("\n");
            }
        } catch (Exception e) {
            sb.append("1. ").append(abbreviateText(searchJson, 800)).append("\n");
        }
        return sb.toString();
    }

    private static String abbreviateText(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }
}
