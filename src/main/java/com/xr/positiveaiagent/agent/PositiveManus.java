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
        
        // 基础配置
        this.setName("PositiveManus");
        this.setMaxSteps(20);
        
        // 提示词设置
        this.setSystemPrompt(
            "你是 PositiveManus，一个全能的 AI 助手。\n\n" +
            "【核心规则】\n" +
            "1. ⚠️ 每个步骤只能调用一个工具！\n" +
            "2. 按照用户需求的顺序执行\n" +
            "3. 同一工具可多次调用，但搜索词必须不同\n" +
            "4. 所有任务完成后必须调用 doTerminate\n\n" +
            "【任务类型识别】\n" +
            "📌 简单搜索：\n" +
            "   - 用户只输入了一个词或短语，没有提到\"图片\"、\"pdf\"等其他要求\n" +
            "   - 执行：searchWeb(直接使用用户输入的内容) → doTerminate\n" +
            "   - ⚠️ 搜索成功后立即结束！\n\n" +
            "📌 图片搜索：\n" +
            "   - 用户输入中包含\"图片\"、\"照片\"、\"picture\"、\"image\"等词\n" +
            "   - 执行：searchImage(去掉\"图片\"等词后的主题) → doTerminate\n\n" +
            "📌 复杂任务：\n" +
            "   - 用户输入包含多个要求（用逗号、顿号或\"并且\"、\"然后\"等连接）\n" +
            "   - 执行：按照用户输入的顺序，逐个执行每个要求\n" +
            "   - ⚠️ 如果需要多次调用同一工具，每次的搜索词必须不同！\n\n" +
            "【可用工具】\n" +
            "- searchWeb: 搜索网页信息\n" +
            "- searchImage: 搜索图片\n" +
            "- generatePDF: 生成PDF文档\n" +
            "- calculate: 数字计算\n" +
            "- calculateFutureDate: 日期计算\n" +
            "- doTerminate: 完成任务\n" +
            "⛔ getCurrentDateTime: 已禁用\n"
        );
        
        this.setNextStepPrompt(
            "【分析用户输入】\n" +
            "仔细查看用户的原始输入，提取实际的关键词。\n\n" +
            "【判断任务类型并选择工具】\n" +
            "1. 如果是简单搜索 → 调用 searchWeb，参数填用户输入的实际内容\n" +
            "2. 如果包含\"图片\" → 调用 searchImage，参数填主题词（去掉\"图片\"二字）\n" +
            "3. 如果是复杂任务 → 按顺序执行，检查已完成的任务，选择下一个\n\n" +
            "【检查进度】\n" +
            "- 查看历史记录，哪些任务已完成？\n" +
            "- 下一个要执行的是什么？\n\n" +
            "【决策】\n" +
            "✅ 每次只选一个工具\n" +
            "✅ 简单搜索成功后立即 doTerminate\n" +
            "✅ 多次使用同一工具时，搜索词必须不同\n\n" +
            "现在选择工具并填入实际参数："
        );
        
        // 初始化对话客户端
        this.setChatClient(
            ChatClient.builder(chatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build()
        );
    }
}
