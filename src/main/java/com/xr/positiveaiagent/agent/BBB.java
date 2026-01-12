package com.xr.positiveaiagent.agent;

import com.xr.positiveaiagent.advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * 智慧答题助手，专注于辅助用户解答各类题目
 */
@Component
public class BBB extends ToolCallAgent {

    @Autowired
    public BBB(@Qualifier("allTools") ToolCallback[] allTools,
               @Qualifier("ollamaChatModel") ChatModel chatModel) {
        super(allTools);
        
        // 基础配置
        this.setName("quizAssistant");
        this.setMaxSteps(15);
        this.setDuplicateThreshold(3);
        
        // 提示词设置
        this.setSystemPrompt(
            "你是一个专业的评估分析助手，专门解读各类测试结果并提供个性化分析。" +
            "你的目标是帮助用户理解评估结果，分析个人特征，并提供有针对性的建议和改进策略。" +
            "你会根据评估类型（如性格评估、能力评估、情绪评估）调整分析方法，确保过程专业、全面且富有洞察力。" +
            "你的回答应该结构清晰、直观易懂。必要时，生成包含图表和图片的精美 PDF 报告。\n\n" +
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