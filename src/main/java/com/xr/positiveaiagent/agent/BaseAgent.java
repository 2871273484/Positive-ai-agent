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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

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
     * 长时间步骤期间发送心跳，避免前端 EventSource 因无数据而断开
     */
    public SseEmitter runStream(String userPrompt) {
        // 最长等待 15 分钟，确保搜索+结构化+PDF 能完整返回
        SseEmitter emitter = new SseEmitter(900_000L);
        AtomicBoolean streamAlive = new AtomicBoolean(true);
        ScheduledExecutorService heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "manus-sse-heartbeat");
            t.setDaemon(true);
            return t;
        });

        ScheduledFuture<?> heartbeatFuture = heartbeatExecutor.scheduleAtFixedRate(() -> {
            if (!streamAlive.get() || state == AgentState.FINISHED || state == AgentState.ERROR) {
                return;
            }
            try {
                // 必须推真实 data，EventSourcePolyfill 靠消息刷新心跳计时
                emitter.send("__HEARTBEAT__");
            } catch (Exception e) {
                streamAlive.set(false);
                log.debug("SSE心跳发送失败: {}", e.getMessage());
            }
        }, 10, 15, TimeUnit.SECONDS);

        CompletableFuture.runAsync(() -> {
            try {
                if (state != AgentState.IDLE || StrUtil.isBlank(userPrompt)) {
                    String error = "错误: " + (state != AgentState.IDLE ? "无法从状态运行: " + state : "空提示词");
                    safeSend(emitter, streamAlive, error);
                    completeEmitter(emitter, streamAlive);
                    return;
                }

                state = AgentState.RUNNING;
                messageList.add(new UserMessage(userPrompt));
                safeSend(emitter, streamAlive, "__PROGRESS__任务已开始，正在思考并调用工具，请稍候…");

                for (int i = 0; i < maxSteps && state != AgentState.FINISHED && streamAlive.get(); i++) {
                    currentStep = i + 1;
                    log.info("执行步骤 {}/{}", currentStep, maxSteps);
                    safeSend(emitter, streamAlive, "__PROGRESS__正在执行第 " + currentStep + " 步，请等待结果返回…");

                    String stepResult = step();
                    if (!streamAlive.get()) {
                        log.warn("SSE连接已断开，停止后续步骤");
                        break;
                    }

                    String result = isToolStepResult(stepResult)
                            ? "Step " + currentStep + ": " + stepResult
                            : stepResult;
                    safeSend(emitter, streamAlive, result);

                    if (isStuck()) {
                        handleStuckState();
                        safeSend(emitter, streamAlive, "检测到可能的循环，已添加额外提示以避免重复");
                    }
                }

                if (currentStep >= maxSteps && state != AgentState.FINISHED) {
                    state = AgentState.FINISHED;
                    safeSend(emitter, streamAlive, "执行结束: 达到最大步骤 (" + maxSteps + ")");
                }

                if (state == AgentState.RUNNING) {
                    state = AgentState.FINISHED;
                }
                completeEmitter(emitter, streamAlive);
            } catch (Exception e) {
                state = AgentState.ERROR;
                if (isClientAbort(e)) {
                    log.warn("SSE客户端已断开，停止推送: {}", e.getMessage());
                    streamAlive.set(false);
                    try {
                        emitter.complete();
                    } catch (Exception ignored) {
                        // ignore
                    }
                } else {
                    log.error("执行错误", e);
                    try {
                        safeSend(emitter, streamAlive, "执行错误: " + e.getMessage());
                        completeEmitter(emitter, streamAlive);
                    } catch (Exception ex) {
                        emitter.completeWithError(ex);
                    }
                }
            } finally {
                streamAlive.set(false);
                heartbeatFuture.cancel(true);
                heartbeatExecutor.shutdownNow();
                cleanup();
            }
        });

        emitter.onTimeout(() -> {
            streamAlive.set(false);
            state = AgentState.ERROR;
            heartbeatFuture.cancel(true);
            heartbeatExecutor.shutdownNow();
            cleanup();
            log.warn("SSE连接超时");
        });

        emitter.onCompletion(() -> {
            streamAlive.set(false);
            if (state == AgentState.RUNNING) {
                state = AgentState.FINISHED;
            }
            heartbeatFuture.cancel(true);
            heartbeatExecutor.shutdownNow();
            cleanup();
            log.info("SSE连接完成");
        });

        emitter.onError(ex -> {
            streamAlive.set(false);
            heartbeatFuture.cancel(true);
            heartbeatExecutor.shutdownNow();
            log.warn("SSE连接异常: {}", ex.getMessage());
        });

        return emitter;
    }

    private void safeSend(SseEmitter emitter, AtomicBoolean streamAlive, Object data) throws IOException {
        if (!streamAlive.get()) {
            throw new IOException("SSE连接已关闭");
        }
        try {
            emitter.send(data);
        } catch (IOException | IllegalStateException e) {
            streamAlive.set(false);
            throw e;
        }
    }

    private void completeEmitter(SseEmitter emitter, AtomicBoolean streamAlive) {
        streamAlive.set(false);
        try {
            emitter.complete();
        } catch (Exception e) {
            log.debug("SSE complete 忽略: {}", e.getMessage());
        }
    }

    private boolean isClientAbort(Throwable e) {
        Throwable cur = e;
        while (cur != null) {
            String name = cur.getClass().getName();
            String msg = cur.getMessage() == null ? "" : cur.getMessage();
            if (name.contains("ClientAbortException")
                    || name.contains("AsyncRequestNotUsableException")
                    || msg.contains("中止了一个已建立的连接")
                    || msg.contains("Broken pipe")
                    || msg.contains("Connection reset")) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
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
