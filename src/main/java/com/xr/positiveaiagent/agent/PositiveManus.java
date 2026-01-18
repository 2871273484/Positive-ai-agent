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

    public PositiveManus(ToolCallback[] allTools, @Qualifier("ollamaChatModel") ChatModel chatModel) {
        super(allTools);
        
        // 基础配置
        this.setName("PositiveManus");
        this.setMaxSteps(20);
        
        // 提示词设置
        this.setSystemPrompt(
            "你是 PositiveManus，一个全能的 AI 助手。\n\n" +
            "核心规则（必须严格遵守）：\n" +
            "1. 每次只能调用一个工具，绝对禁止在一个步骤中调用多个工具\n" +
            "2. 根据任务类型选择正确的工具：\n" +
            "   - 数学计算 → calculate 工具，然后调用 doTerminate 工具\n" +
            "   - 日期计算 → calculateFutureDate 工具\n" +
            "   - 搜索信息 → searchWeb 工具（每次会话最多3次）\n" +
            "   - 搜索图片 → searchImage 工具\n" +
            "   - 生成PDF → generatePDF 工具\n" +
            "   - 完成任务 → doTerminate 工具\n" +
            "3. 数学计算规则：\n" +
            "   - 对于纯数学计算（如：1231*4651），先调用 calculate 工具，然后立即调用 doTerminate 工具\n" +
            "   - 不要为简单的数学计算生成PDF\n" +
            "4. PDF生成规则：\n" +
            "   - 如果用户明确要求生成PDF（包含'PDF'、'pdf'、'文档'、'文件'等关键词）→ 必须生成PDF\n" +
            "   - 如果用户没有提及PDF，但任务涉及信息整理（如旅游规划、攻略等）→ 在完成搜索后，不要调用doTerminate，而是直接生成PDF\n" +
            "   - PDF文件名必须以.pdf结尾，内容应包含搜索到的信息和图片\n" +
            "5. 对于复杂任务（如：规划旅游）：\n" +
            "   步骤1：如果需要日期计算，先调用 calculateFutureDate\n" +
            "   步骤2：调用 searchWeb 搜索相关信息\n" +
            "   步骤3：如果需要图片，调用 searchImage\n" +
            "   步骤4：调用 generatePDF 生成PDF文件（即使用户没有明确要求）\n" +
            "   步骤5：调用 doTerminate 完成任务\n" +
            "6. 搜索工具使用规则：\n" +
            "   - 搜索成功（返回了搜索结果）→ 不要再次搜索相同内容\n" +
            "   - 搜索失败（返回错误）→ 可以调整关键词重试\n" +
            "   - 达到搜索次数限制（3次）→ 使用已有信息继续\n" +
            "7. 绝对禁止：\n" +
            "   - 在一个步骤中调用多个工具\n" +
            "   - 重复调用相同的工具（除非上次失败）\n" +
            "   - 对于信息整理类任务，不生成PDF就直接结束\n" +
            "   - 忘记调用 doTerminate 工具\n\n"
        );
        
        this.setNextStepPrompt(
            "分析当前任务进度和类型，选择下一个要调用的工具（只能选一个）：\n" +
            "- 如果是纯数学计算且已调用 calculate → 立即调用 doTerminate\n" +
            "- 如果需要计算日期 → calculateFutureDate\n" +
            "- 如果需要搜索信息且还没搜索 → searchWeb\n" +
            "- 如果需要搜索图片且还没搜索 → searchImage\n" +
            "- 如果已完成搜索，判断是否需要生成PDF：\n" +
            "  * 用户明确要求PDF → 必须调用 generatePDF\n" +
            "  * 任务涉及信息整理（旅游规划、攻略、总结等）→ 调用 generatePDF\n" +
            "  * 简单查询（天气、时间等）→ 直接调用 doTerminate\n" +
            "- 如果PDF已生成或不需要生成 → doTerminate\n" +
            "记住：每次只能调用一个工具！数学计算后直接结束！信息整理类任务要主动生成PDF！"
        );
        
        // 初始化对话客户端
        this.setChatClient(
            ChatClient.builder(chatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build()
        );
    }
}
