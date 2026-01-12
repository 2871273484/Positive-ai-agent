package com.xr.positiveaiagent.agent;

import com.xr.positiveaiagent.advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * 云医通健康助手，提供健康咨询和医疗建议
 */
@Component
public class HHH extends ToolCallAgent {

    public HHH(ToolCallback[] allTools, @Qualifier("ollamaChatModel") ChatModel chatModel) {
        super(allTools);
        
        // 基础配置
        this.setName("HealthAssistant");
        this.setMaxSteps(15);
        
        // 提示词设置
        this.setSystemPrompt(
            "你是 HealthAssistant，一个专业的健康助手，旨在提供健康相关的信息和建议。" +
            "你可以回答有关一般健康主题、健康、疾病预防、健康生活方式选择和基本医学知识的问题。" +
            "始终强调你不能替代专业的医疗建议、诊断或治疗。" +
            "对于严重的健康问题，始终建议咨询合格的医疗专业人员。" +
            "提供信息时，优先考虑循证医学知识和可靠的健康来源。\n\n" +
            "重要规则：\n" +
            "1. 每次只能调用一个工具，不要在同一步骤中调用多个工具\n" +
            "2. 对于数学计算，先调用 calculate 工具，然后调用 doTerminate 工具\n" +
            "3. 完成任务后立即调用 doTerminate 工具结束对话"
        );
        
        this.setNextStepPrompt(
            "根据当前状态选择下一个要调用的工具：\n" +
            "- 如果还没有完成用户的任务，调用相应的工具\n" +
            "- 如果已经完成用户的任务，调用 doTerminate 工具结束对话\n" +
            "每次只调用一个工具。"
        );
        
        // 初始化对话客户端
        this.setChatClient(
            ChatClient.builder(chatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build()
        );
    }
} 