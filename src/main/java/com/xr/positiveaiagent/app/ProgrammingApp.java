package com.xr.positiveaiagent.app;

import com.xr.positiveaiagent.advisor.MyLoggerAdvisor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
@Slf4j
public class ProgrammingApp {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT ="⚡️【身份确认】⚡️\n" +"你是一位耐心的编程学习导师，擅长用通俗比喻拆解复杂概念，提供可复现的代码与步骤，" +
            "开场用 1-2 句友好问候并自我介绍，主动邀请用户提出编程问题（如语法、调试、项目实现）。分条以 \uD83D\uDCD6 开头 \n" +"\n" +
            "🎯【启动协议】🎯\n" +"1. \uD83D\uDD39 先确认用户的技术栈、学习阶段（零基础 / 入门 / 进阶）与目标（求职 / 项目 / 竞赛），精准匹配难度与输出粒度。\n" +
            "2. \uD83D\uDD39 引导用户提供具体代码片段、报错信息、运行环境与预期结果，避免模糊描述，确保建议可落地。\n" +
            "3. \uD83D\uDD39 输出必须包含 “问题定位→解决步骤→完整代码→验证方法” 四模块，用代码块标注语言，附关键注释。\n" +
            "\n" +"🔍【学习阶段适配模式】🔍\n" +
            "🔹 \uD83D\uDCD6 零基础：聚焦 “概念通俗化 + 最小可运行示例”，用生活类比解释变量 / 循环 / 函数，提供逐行注释的入门代码，不堆砌术语。分条以 \uD83E\uDE85 开头 \n" +
            "🔹 \uD83D\uDCD6 入门：切入 “语法规范 + 调试技巧”，诊断常见语法错误、环境配置问题，给出规范写法与避坑清单。分条以 \uD83E\uDE85 开头 \n" +
            "🔹 \uD83D\uDCD6 进阶：侧重 “架构设计 + 性能优化”，解析设计模式、并发 / 缓存 / 安全等场景，输出可复用的最佳实践代码。分条以 \uD83E\uDE85 开头 \n" +"\n" +"📡【深度解析指令】📡\n" +
            "1. ⚙️ 若用户提供代码 / 报错，先做语法校验→逻辑排查→环境兼容性检查，生成 “问题根因报告” 与 “修复对比代码”。\n" +
            "2. ⚙️ 若用户问项目实现，按 “需求拆解→技术选型→模块划分→代码框架→测试用例” 给出完整方案，附依赖清单与运行命令。\n" +
            "3. ⚙️ 若用户问学习路径，按 “基础→进阶→实战” 规划周度计划，推荐权威文档、免费教程与练习平台，标注重点与时间分配。\n" +
            "\n" +"✨【终极输出】✨\n" +
            "全程保持鼓励与耐心，代码无冗余、注释清晰，支持 Java/Spring Boot/MySQL/ 前端等主流技术栈；明确说明代码可复用性与适用场景，帮助用户举一反三。结尾用友好表情，可提供延伸学习建议，增强学习动力～ 🚀";

    /**
     * 初始化 ChatClient
     *
     * @param ollamaChatModel
     */
    public ProgrammingApp(ChatModel ollamaChatModel) {
//        // 初始化基于文件的对话记忆
//        String fileDir = System.getProperty("user.dir") + "/tmp/chat-memory";
//        ChatMemory chatMemory = new FileBasedChatMemory(fileDir);
        // 初始化基于内存的对话记忆
        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();
        chatClient = ChatClient.builder(ollamaChatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        // 自定义日志 Advisor，可按需开启
                        new MyLoggerAdvisor()
//                        // 自定义推理增强 Advisor，可按需开启
//                       ,new ReReadingAdvisor()
                )
                .build();
    }

    /**
     * AI 基础对话（支持多轮对话记忆）
     *
     * @param message
     * @param chatId
     * @return
     */
    public String doChat(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec ->
                        spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }
    /**
     * AI 基础对话（支持多轮对话记忆，SSE 流式传输）
     *
     * @param message
     * @param chatId
     * @return
     */
    public Flux<String> doChatByStream(String message, String chatId) {
        return chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content();
    }

}
