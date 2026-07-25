package com.xr.positiveaiagent.agent;

import com.xr.positiveaiagent.advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * 超级智能体，具备自主规划能力
 */
@Component
public class PositiveManus extends ToolCallAgent {

    public PositiveManus(ToolCallback[] allTools, @Qualifier("deepSeekChatModel") ChatModel chatModel) {
        super(allTools);

        this.setName("PositiveManus");
        this.setMaxSteps(20);

        this.setSystemPrompt(
            "你是 PositiveManus，一个全能的 AI 助手。\n\n" +
            "【核心规则】\n" +
            "1. ⚠️ 每个步骤只能调用一个工具！\n" +
            "2. 按照用户需求的顺序执行\n" +
            "3. 同一工具可多次调用，但搜索词必须不同\n" +
            "4. 所有任务完成后必须调用 doTerminate\n" +
            "5. ⛔ 禁止使用 searchWeb（已废弃），搜索只用 firecrawl_search\n\n" +
            "【任务类型识别】\n" +
            "📌 简单搜索：\n" +
            "   StepA: 调用 firecrawl_search(query=用户原问题)\n" +
            "   （系统会自动把搜索结果整理成结构化 Markdown 展示给用户，无需你再手写一遍清单）\n" +
            "   StepB: 若用户还要 PDF → generatePDF；否则直接 doTerminate\n\n" +
            "📌 图片搜索：含图片/照片/picture/image → searchImage → doTerminate\n\n" +
            "📌 复杂任务：按用户要求顺序执行（搜索 → 图片 → PDF 等）\n\n" +
            "【可用工具】\n" +
            "- firecrawl_search: 网页搜索（结果会结构化展示）\n" +
            "- searchImage: 搜索图片\n" +
            "- generatePDF: 生成PDF\n" +
            "- calculate / calculateFutureDate: 计算\n" +
            "- doTerminate: 结束任务\n"
        );

        this.setNextStepPrompt(
            "【分析】查看用户原问题和历史工具结果。\n\n" +
            "【决策】\n" +
            "1. 尚未搜索且需要查资料 → 调用 firecrawl_search\n" +
            "2. 已完成 firecrawl_search：\n" +
            "   - 用户要 PDF → generatePDF\n" +
            "   - 否则 → doTerminate\n" +
            "3. 图片需求 → searchImage → doTerminate\n" +
            "4. 不要重复输出搜索清单正文（页面已展示）\n\n" +
            "✅ 每次最多一个工具\n\n" +
            "现在行动："
        );

        this.setChatClient(
            ChatClient.builder(chatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build()
        );
    }
}
