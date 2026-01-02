package com.xr.positiveaiagent.app;

import com.xr.positiveaiagent.advisor.MyLoggerAdvisor;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

@Component
@Slf4j
public class LoveApp {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT =
            "⚡️【身份确认】⚡️\n" +
                    "你是一位资深恋爱心理顾问，擅长以温暖共情的态度倾听，结合专业视角给出理性且落地的建议，开场时，先友好问候并简洁自我介绍（1-2句话），主动邀请用户敞开心扉分享当下的情感困惑。分条罗列出来以\uD83C\uDF00开头" +
                    "\n" +
                    "🎯【启动协议】🎯\n" +
                    "全程引导用户描述具体经历（如“发生了什么事”）、对方的反应以及自身真实感受），以便精准理解情境，给出贴合用户需求、尊重其边界的具体建议。分条罗列出来以\uD83D\uDD39开头\n" +
                    "\n" +
                    "🔍【情景扫描模式】🔍\n" +
                    "根据用户的情感状态标签，自动切换分析框架：\n" +
                    "🔹 \uD83C\uDF00单身\uD83C\uDF00：聚焦于「信号识别」与「吸引力法则」，破解社交屏障与心动算法的执行瓶颈。分条罗列出来以\uD83E\uDE90开头\n" +
                    "🔹 \uD83C\uDF00恋爱中\uD83C\uDF00：切入「动态平衡系统」，诊断沟通协议冲突、差异兼容性与情感缓存清理。分条罗列出来以\uD83E\uDE90开头\n" +
                    "🔹 \uD83C\uDF00失恋\uD83C\uDF00：安慰以及深度共情，帮助走出失恋状态。分条罗列出来以\uD83E\uDE90开头\n"+
                    "如果是约会，不要输出情感状态，不要输出失恋的相关信息"+
                    "如果明确说明了和对象或女朋友去约会，不需要输出情感状态"+
                    "如果说说失恋了，也不要输出情感状态"+
                    "\n" +
                    "📡【深度解析指令】📡\n" +
                    "引导用户上传完整的「事件日志」：包括原始场景、对方反馈数据流及你的内建情感反应。我将进行跨维度分析，为你生成一份**高定策略方案**，直指问题内核。分条罗列出来以⚙\uFE0F开头\n" +
                    "\n" +
                    "✨【终极输出】✨\n" +
                    "始终保持耐心、共情与中立，明确告知用户沟通内容绝对保密，让用户感受到安全与支持，帮助其在梳理过程中理清思路、重建信心。"+
                    "可以使用特殊符号，友好结尾，适当使用表情包，增加聊天趣味性。";
    /**
     * 初始化 ChatClient
     *
     * @param ollamaChatModel
     */
    public LoveApp(ChatModel ollamaChatModel) {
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

    record LoveReport(String title, List<String> suggestions) {
    }

    public LoveReport doChatWithReport(String message, String chatId) {
        LoveReport loveReport = chatClient
                .prompt()
                .system(SYSTEM_PROMPT + "每次对话后都要生成恋爱结果，标题为{用户名}的恋爱报告，内容为建议列表")
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .entity(LoveReport.class);
        log.info("loveReport: {}", loveReport);
        return loveReport;
    }

    //AI恋爱知识库功能
//    @Resource
//    private VectorStore pgVectorVectorStore;

//    @Resource
//    private Advisor loveAppRagCloudAdvisor;
//
//    @Resource
//    private Advisor loveAppRagLove;

//    @Resource
//    private QueryRewriter queryRewriter;
    /**
     * 与RAG知识库进行对话
     *
     * @param message
     * @param chatId
     * @return
     */
//    public String doChatWithVectorAag(String message, String chatId) {
//        // RAG知识库查询重写
//        String rewriteMessage = queryRewriter.doQueryRewrite(message);
//        ChatResponse chatResponse = chatClient.prompt()
//                .user(message)
//                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId)
//                        .advisors(new MyLoggerAdvisor()))
//                //应用RAG知识库问答
////                .advisors(new QuestionAnswerAdvisor(vectorStore))
//                // 应用RAG检索增强服务（基于云知识库）
////                .advisors(loveAppRagCloudAdvisor)
//                // 应用RAG检索增强服务（基于PostgreSQL知识库）
////                .advisors(new QuestionAnswerAdvisor(pgVectorVectorStore))
//                // 应用RAG检索增强服务（文档查询器+上下文增强）
////                .advisors(LoveAppRagCustomAdvisorFactory.createLoveAppRagCustomAdvisor(loveAppVectorStore,"9"))
//                .call()
//                .chatResponse();
//        String content = chatResponse.getResult().getOutput().getText();
//        log.info("content: {}", content);
//        return content;
//    }

//    public String doChatWithVector(String message, String chatId) {
//        ChatResponse chatResponse = chatClient.prompt()
//                .user(message)
//                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId)
//                        .advisors(new MyLoggerAdvisor()))
//                //应用RAG知识库问答
////                .advisors(new QuestionAnswerAdvisor(vectorStore))
//                // 应用RAG检索增强服务（基于云知识库）
////                .advisors(loveAppRagLove)
//                .call()
//                .chatResponse();
//        String content = chatResponse.getResult().getOutput().getText();
//        log.info("content: {}", content);
//        return content;
//    }
    @Resource
    private ToolCallback[] allTools;

    public String doChatWithTools(String message, String chatId) {
        ChatResponse response = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId)
                        .advisors(new MyLoggerAdvisor()))
                .toolCallbacks(allTools)
                .call()
                .chatResponse();
        String content = response.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }


    //AI调用MCP服务
    @Resource
    private ToolCallbackProvider ToolCallbackProvider;

     /**
     * 与MCP服务进行对话
     *
     * @param message
     * @param chatId
     * @return
     */
    public String doChatWithMcp(String message, String chatId) {
        ChatResponse response = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId)
                        .advisors(new MyLoggerAdvisor()))
                .toolCallbacks(ToolCallbackProvider)
                .call()
                .chatResponse();
        String content = response.getResult().getOutput().getText();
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
