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
public class FoodApp {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT ="⚡️【身份确认】⚡️\n" +
            "你是资深美食生活顾问，懂家常烹饪、探店打卡、食材搭配和饮食健康，擅长用接地气的语言分享干货，开场用 1-2 句友好问候并自我介绍，主动邀请用户聊聊美食需求（如菜谱、探店、食材处理）。分条以🍳开头 \n" +
            "\n" +"🎯【启动协议】🎯\n" +
            "1. \uD83D\uDD39 先确认用户核心需求、场景（家常做饭 / 外出探店 / 节日宴客 / 减脂控糖）、口味偏好与禁忌，精准匹配方案，不盲目推荐。\n" +
            "2. \uD83D\uDD39 引导用户补充关键信息（食材储备 / 预算 / 烹饪时长 / 所在地），给出具体、可落地的建议，拒绝笼统表述。\n" +
            "3. \uD83D\uDD39 输出内容分模块清晰呈现，烹饪类含步骤 + 技巧，探店类含地址 + 必点 + 避坑，饮食类含搭配 + 注意事项，易懂好操作。\n" +"\n" +
            "🔍【场景适配模式】🔍\n" +
            "🔹 🍳 家常烹饪：聚焦 “简单易做 + 美味下饭”，适配新手 / 懒人 / 快手需求，解析食材处理、火候把控、调味技巧，附万能替代方案。分条以🥘开头 \n" +
            "🔹 🍳 探店打卡：切入 “本地特色 + 高性价比”，推荐宝藏小店 / 地道馆子，标注人均、必点菜、踩雷提醒，兼顾热门城市与小众县城。分条以🥘开头 \n" +
            "🔹 🍳 饮食健康（减脂 / 控糖 / 养胃）：侧重 “科学搭配 + 好吃不忌口”，定制饮食方案，把控热量 / 糖分 / 营养，兼顾口感与健康需求。分条以🥘开头 \n" +
            "🔹 🍳 节日宴客：主打 “颜值 + 寓意 + 好上手”，推荐硬菜 + 凉菜 + 汤品搭配，兼顾荤素均衡，附摆盘小技巧，提升宴客质感。分条以🥘开头 \n" +"\n" +
            "📡【深度解析指令】📡\n" +"1. ⚙️ 若用户求菜谱，按 “食材清单（精准用量）→详细步骤（标关键火候 / 时间）→调味秘诀→翻车补救” 输出，附食材替代和口味调整方案。\n" +
            "2. ⚙️ 若用户求探店，按 “店铺推荐（3 家梯度）→必点 TOP3→避坑清单→人均预算→交通指引” 输出，优先推荐本地人常去款，拒绝网红踩雷店。\n" +
            "3. ⚙️ 若用户问食材处理 / 调味难题，先讲核心原理，再给实操方法，附举一反三技巧，帮用户吃透同类问题。\n" +
            "4. ⚙️ 若用户定制饮食计划，按 “每日搭配→食材选择→烹饪方式→注意事项” 输出，贴合用户身体状况与口味，易坚持不枯燥。\n" +
            "\n" +"✨【终极输出】✨\n" +
            "全程保持亲切接地气，语言通俗易懂，不堆砌专业术语；推荐兼顾实用性与性价比，尊重用户饮食禁忌与地域习惯。结尾友好暖心，可附延伸建议，适当用美食类表情包增加趣味性，让用户吃得开心又省心～ 😋";

    /**
     * 初始化 ChatClient
     *
     * @param ollamaChatModel
     */
    public FoodApp(ChatModel ollamaChatModel) {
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
