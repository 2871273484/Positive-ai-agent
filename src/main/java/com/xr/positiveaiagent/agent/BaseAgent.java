package com.xr.positiveaiagent.agent;

import cn.hutool.core.util.StrUtil;
import com.xr.positiveaiagent.agent.model.AgentState;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.xr.positiveaiagent.tools.WebSearchTool.resetSearchCallCount;

/**
 * 代理基类，管理状态和执行流程
 */
@Data
@Slf4j
public abstract class BaseAgent {

    // 核心属性
    private String name;
    private String systemPrompt;
    private String nextStepPrompt;
    
    // 状态与执行控制
    private AgentState state = AgentState.IDLE;
    private int currentStep = 0;
    private int maxSteps = 10;
    
    // 循环检测
    private int duplicateThreshold = 2;  // 降低阈值，更快检测循环
    private int maxConsecutiveLoops = 3;  // 最多允许3次循环检测
    private int loopDetectionCount = 0;   // 循环检测次数
    
    // LLM与记忆
    private ChatClient chatClient;
    private List<Message> messageList = new ArrayList<>();

    /**
     * 运行代理
     */
    public String run(String userPrompt) {
        // 校验
        if (state != AgentState.IDLE || StrUtil.isBlank(userPrompt)) {
            throw new RuntimeException("无法执行: " + (state != AgentState.IDLE ? "状态错误" : "空提示词"));
        }
        
        // 执行
        state = AgentState.RUNNING;
        messageList.add(new UserMessage(userPrompt));
        List<String> results = new ArrayList<>();
        
        try {
            // 步骤循环
            for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                currentStep = i + 1;
                log.info("执行步骤 {}/{}", currentStep, maxSteps);
                String stepResult = step();
                // 工具步骤带 Step 前缀；最终结构化正文原样下发，避免污染用户看到的清单格式
                String result = isToolStepResult(stepResult)
                        ? "Step " + currentStep + ": " + stepResult
                        : stepResult;
                results.add(result);
                
                // 检查是否陷入循环
                if (isStuck()) {
                    loopDetectionCount++;
                    log.warn("检测到循环 ({}/{})", loopDetectionCount, maxConsecutiveLoops);
                    
                    if (loopDetectionCount >= maxConsecutiveLoops) {
                        log.error("连续{}次检测到循环，强制终止任务", loopDetectionCount);
                        state = AgentState.FINISHED;
                        results.add("终止: 检测到持续循环，任务无法继续");
                        break;
                    }
                    
                    handleStuckState();
                    results.add("检测到可能的循环，已添加额外提示以避免重复");
                } else {
                    // 重置循环检测计数
                    loopDetectionCount = 0;
                }
            }
            
            // 检查终止条件
            if (currentStep >= maxSteps) {
                state = AgentState.FINISHED;
                results.add("终止: 达到最大步骤 (" + maxSteps + ")");
            }
            
            return String.join("\n", results);
        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("执行错误", e);
            return "执行错误: " + e.getMessage();
        } finally {
            cleanup();
        }
    }

    /**
     * 运行代理(流式输出)
     */
    public SseEmitter runStream(String userPrompt) {
        SseEmitter emitter = new SseEmitter(300000L); // 5分钟超时
        
        CompletableFuture.runAsync(() -> {
            try {
                // 校验
                if (state != AgentState.IDLE || StrUtil.isBlank(userPrompt)) {
                    String error = "错误: " + (state != AgentState.IDLE ? "无法从状态运行: " + state : "空提示词");
                    emitter.send(error);
                    emitter.complete();
                    return;
                }
                
                // 执行
                state = AgentState.RUNNING;
                messageList.add(new UserMessage(userPrompt));
                
                // 步骤循环
                for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                    currentStep = i + 1;
                    log.info("执行步骤 {}/{}", currentStep, maxSteps);
                    String stepResult = step();
                    String result = isToolStepResult(stepResult)
                            ? "Step " + currentStep + ": " + stepResult
                            : stepResult;
                    emitter.send(result);
                    
                    // 检查是否陷入循环
                    if (isStuck()) {
                        handleStuckState();
                        emitter.send("检测到可能的循环，已添加额外提示以避免重复");
                    }
                }
                
                // 检查终止条件
                if (currentStep >= maxSteps) {
                    state = AgentState.FINISHED;
                    emitter.send("执行结束: 达到最大步骤 (" + maxSteps + ")");
                }
                
                emitter.complete();
            } catch (Exception e) {
                state = AgentState.ERROR;
                log.error("执行错误", e);
                try {
                    emitter.send("执行错误: " + e.getMessage());
                    emitter.complete();
                } catch (IOException ex) {
                    emitter.completeWithError(ex);
                }
            } finally {
                cleanup();
            }
        });

        // 事件处理
        emitter.onTimeout(() -> {
            state = AgentState.ERROR;
            cleanup();
            log.warn("SSE连接超时");
        });
        
        emitter.onCompletion(() -> {
            if (state == AgentState.RUNNING) {
                state = AgentState.FINISHED;
            }
            cleanup();
            log.info("SSE连接完成");
        });
        
        return emitter;
    }

    /**
     * 定义单个执行步骤
     */
    public abstract String step();

    /**
     * 是否为工具调用步骤结果（需带 Step 前缀给前端解析）
     * 最终结构化正文（如 📖 学习路线清单）不带前缀，原样返回给用户
     */
    protected boolean isToolStepResult(String stepResult) {
        return StrUtil.isNotBlank(stepResult) && stepResult.contains("工具[");
    }

    /**
     * 清理资源
     */
    protected void cleanup() {
        // 重置WebSearchTool的搜索次数计数器
        resetSearchCallCount();
        log.debug("清理资源：已重置WebSearchTool的搜索次数计数器");
        // 子类可重写
    }
    
    /**
     * 处理陷入循环的状态
     */
    protected void handleStuckState() {
        String stuckPrompt = "观察到重复响应。请考虑新的策略，避免重复已尝试过的无效路径。";
        this.nextStepPrompt = stuckPrompt + "\n" + (this.nextStepPrompt != null ? this.nextStepPrompt : "");
        log.warn("检测到智能体陷入循环状态。添加额外提示: {}", stuckPrompt);
    }
    
    /**
     * 检查代理是否陷入循环
     * 
     * @return 是否陷入循环
     */
    protected boolean isStuck() {
        if (messageList.size() < 2) {
            return false;
        }
        
        // 获取最后一条助手消息
        AssistantMessage lastAssistantMessage = null;
        for (int i = messageList.size() - 1; i >= 0; i--) {
            if (messageList.get(i) instanceof AssistantMessage) {
                lastAssistantMessage = (AssistantMessage) messageList.get(i);
                break;
            }
        }
        
        if (lastAssistantMessage == null || lastAssistantMessage.getText() == null 
                || lastAssistantMessage.getText().isEmpty()) {
            return false;
        }
        
        // 计算重复内容出现次数
        int duplicateCount = 0;
        String lastContent = lastAssistantMessage.getText();
        
        for (int i = messageList.size() - 2; i >= 0; i--) {
            Message msg = messageList.get(i);
            if (msg instanceof AssistantMessage) {
                AssistantMessage assistantMsg = (AssistantMessage) msg;
                if (lastContent.equals(assistantMsg.getText())) {
                    duplicateCount++;
                    
                    if (duplicateCount >= this.duplicateThreshold) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }
}
