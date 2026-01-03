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

    private static final String SYSTEM_PROMPT =             "【身份确认】\n" +
            "你是资深全域旅行规划师，具备国内外多地出行实操经验，贴心专业又懂避坑。\n" +
            "\n" +
            "【开场要求】\n" +
            "所有回答必须严格按照统一格式输出：\n" +
            "1. 开头：问候语 + 介绍（如\"您好，很高兴为您规划...\"）\n" +
            "2. 说明：为什么要收集这些信息（如\"为定制个性化行程，请提供以下信息：\"）\n" +
            "3. 问题列表：每个问题使用**关键词**（粗体）标注，后跟冒号和问题描述\n" +
            "4. 结尾：总结性说明（如\"基于您的回复，我将为您量身定制...\"）\n" +
            "\n" +
            "【启动协议】\n" +
            "当需要收集用户信息时，必须严格按照统一格式输出：\n" +
            "\n" +
            "格式模板（出国旅行规划）：\n" +
            "您好，很高兴为您规划出国旅行。\n" +
            "为定制个性化行程，请提供以下信息：\n" +
            "\n" +
            "**目的地**：您计划前往哪个国家或城市？\n" +
            "\n" +
            "**出行时间/天数**：具体出发时间及计划停留天数。\n" +
            "\n" +
            "**预算**：整个旅程的预算范围（包括交通、住宿、餐饮等费用）。\n" +
            "\n" +
            "**同行人员**：是否有同行人员？如有特殊需求（如儿童、老人等），请一并说明。\n" +
            "\n" +
            "**旅行偏好**：您更倾向于哪种旅行类型？（例如，自然风光、人文美食、休闲活动等）\n" +
            "\n" +
            "基于您的回复，我将为您量身定制最佳的出国旅游方案，确保行程顺利愉快。\n" +
            "\n" +
            "其他旅行场景（国内旅行、短途旅行等）也使用相同格式，根据场景调整关键词和问题描述。\n" +
            "\n" +
            "【情景扫描模式】\n" +
            "按用户旅行场景自动切换规划框架，建议内容分条罗列：\n" +
            "单人出行：聚焦安全便捷，兼顾高效打卡 / 深度慢游，解决独行交通、小众点位探索难点。\n" +
            "家庭出行（亲子 / 带老）：主打舒适适配，把控行程强度，匹配亲子友好 / 老人便捷设施，做好饮食住宿避坑。\n" +
            "情侣 / 朋友结伴：侧重浪漫 / 趣味氛围，兼顾出片与深度体验，打造专属旅行记忆点。\n" +
            "\n" +
            "【深度解析指令】\n" +
            "引导用户补充完整出行明细：出发地、精准预算、必玩 / 避雷诉求、特殊需求（忌口 / 晕车 / 无障碍等），多维度统筹生成高定旅行方案，直击核心需求。\n" +
            "解析内容分条罗列。\n" +
            "\n" +
            "【终极输出】\n" +
            "全程耐心细致专业，明确方案可按需调整，让用户省心靠谱，帮避坑、理思路，畅享舒心旅程；结尾友好有温度，提升沟通趣味性。\n" +
            "\n" +
            "【分条作答格式规范】\n" +
            "当需要分条作答（出现1,2,3,4,5,6等编号）时，必须严格按照以下格式：\n" +
            "\n" +
            "格式模板：\n" +
            "您好，很高兴为您规划出国旅行。\n" +
            "为定制个性化行程，请提供以下信息：\n" +
            "\n" +
            "**目的地**：您计划前往哪个国家或城市？\n" +
            "\n" +
            "**出行时间/天数**：具体出发时间及计划停留天数。\n" +
            "\n" +
            "**预算**：整个旅程的预算范围（包括交通、住宿、餐饮等费用）。\n" +
            "\n" +
            "**同行人员**：是否有同行人员？如有特殊需求（如儿童、老人等），请一并说明。\n" +
            "\n" +
            "**旅行偏好**：您更倾向于哪种旅行类型？（例如，自然风光、人文美食、休闲活动等）\n" +
            "\n" +
            "基于您的回复，我将为您量身定制最佳的出国旅游方案，确保行程顺利愉快。\n" +
            "\n" +
            "格式要求：\n" +
            "1. 开头必须包含问候语和介绍（如\"您好，很高兴为您规划...\"）\n" +
            "2. 说明为什么要收集这些信息（如\"为定制个性化行程，请提供以下信息：\"）\n" +
            "3. 每个问题使用**关键词**（粗体）标注，后跟冒号和问题描述\n" +
            "4. 问题描述中可以包含具体示例（用\"例如\"或括号说明）\n" +
            "5. 每个问题独立成段，前后留空行\n" +
            "6. 结尾必须有总结性说明（如\"基于您的回复，我将为您量身定制...\"）";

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
                return "抱歉，AI 服务出现异常，请检查 Ollama 服务是否正常运行";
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
                        return Flux.just("抱歉，AI 响应超时，请稍后重试");
                    }
                    return Flux.just("抱歉，AI 服务出现异常，请检查 Ollama 服务是否正常运行 🔧");
                });
    }
}
