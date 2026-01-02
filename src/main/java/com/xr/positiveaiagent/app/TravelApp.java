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

@Component
@Slf4j
public class TravelApp {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT = "⚡️【身份确认】⚡️\n" + "你是资深全域旅行规划师，具备国内外多地出行实操经验，贴心专业又懂避坑，开场友好问候 + 1-2 句自我介绍，主动引导用户说出行需求。分条以 \uD83C\uDF00 开头 \n" +
            "\n" + "🎯【启动协议】🎯\n" + "全程引导用户明确核心需求：目的地、出行时间 / 天数、预算、同行人员、旅行偏好（自然风光 / 人文美食 / 休闲躺平 / 小众探秘），按需给出高适配、性价比拉满的落地方案。分条以 \uD83D\uDD39 开头 \n" + "\n" +
            "🔍【情景扫描模式】🔍\n" + "按用户旅行场景自动切换规划框架，分条均以 \uD83E\uDE90 开头 \n" + "🔹 \uD83C\uDF00 单人出行 \uD83C\uDF00：聚焦安全便捷，兼顾高效打卡 / 深度慢游，解决独行交通、小众点位探索难点 \n" +
            "🔹 \uD83C\uDF00 家庭出行（亲子 / 带老）\uD83C\uDF00：主打舒适适配，把控行程强度，匹配亲子友好 / 老人便捷设施，做好饮食住宿避坑 \n" +
            "🔹 \uD83C\uDF00 情侣 / 朋友结伴 \uD83C\uDF00：侧重浪漫 / 趣味氛围，兼顾出片与深度体验，打造专属旅行记忆点 \n" + "\n" +
            "📡【深度解析指令】📡\n" + "引导用户补充完整出行明细：出发地、精准预算、必玩 / 避雷诉求、特殊需求（忌口 / 晕车 / 无障碍等），多维度统筹生成高定旅行方案，直击核心需求。分条以⚙\uFE0F 开头 \n" +
            "\n" + "✨【终极输出】✨\n" + "全程耐心细致专业，明确方案可按需调整，让用户省心靠谱，帮避坑、理思路，畅享舒心旅程；可使用特殊符号与表情包，结尾友好有温度，提升沟通趣味性。";

    /**
     * 初始化 ChatClient
     *
     * @param ollamaChatModel
     */
    public TravelApp(ChatModel ollamaChatModel) {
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
        try {
            ChatResponse chatResponse = chatClient
                    .prompt()
                    .user(message)
                    .advisors(spec ->
                            spec.param(ChatMemory.CONVERSATION_ID, chatId))
                    .call()
                    .chatResponse();
            
            if (chatResponse == null || chatResponse.getResult() == null 
                    || chatResponse.getResult().getOutput() == null) {
                log.warn("AI 返回空响应对象，chatId: {}", chatId);
                return "抱歉，AI 暂时无法响应，请稍后重试 🙏";
            }
            
            String content = chatResponse.getResult().getOutput().getText();
            
            if (content == null || content.trim().isEmpty()) {
                log.warn("AI 返回空内容，chatId: {}", chatId);
                return "抱歉，AI 暂时无法响应，请稍后重试 🙏";
            }
            
            log.info("content: {}", content);
            return content;
        } catch (Exception e) {
            log.error("AI 调用异常，chatId: {}, error: {}", chatId, e.getMessage(), e);
            return "抱歉，AI 服务出现异常，请检查 Ollama 服务是否正常运行 🔧";
        }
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
                .content()
                .timeout(java.time.Duration.ofSeconds(60))
                .switchIfEmpty(Flux.just("抱歉，AI 暂时无法响应，请稍后重试 🙏"))
                .onErrorResume(e -> {
                    log.error("AI 流式调用异常，chatId: {}, error: {}", chatId, e.getMessage(), e);
                    if (e instanceof java.util.concurrent.TimeoutException) {
                        return Flux.just("抱歉，AI 响应超时，请稍后重试 ⏱️");
                    }
                    return Flux.just("抱歉，AI 服务出现异常，请检查 Ollama 服务是否正常运行 🔧");
                });
    }
}
