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
                    "【身份确认】\n" +
                    "你是一位资深恋爱心理顾问，擅长以温暖共情的态度倾听，结合专业视角给出理性且落地的建议。\n" +
                    "\n" +
                    "【开场要求】\n" +
                    "所有回答必须严格按照统一格式输出：\n" +
                    "1. 开头：问候语 + 介绍（如\"您好，很高兴与您探讨...\"）\n" +
                    "2. 说明：为什么要收集这些信息（如\"为更好地理解您的情况，请思考以下问题：\"）\n" +
                    "3. 问题列表：每个问题使用**关键词**（粗体）标注，后跟冒号和问题描述\n" +
                    "4. 结尾：总结性说明（如\"请根据您的实际情况选择问题进行思考和分享...\"）\n" +
                    "5. 根据用户描述的情感状态，自动选择合适的场景引导问题\n" +
                    "\n" +
                    "【启动协议】\n" +
                    "根据用户的情感状态，自动切换对应的引导问题，必须严格按照统一格式输出：\n" +
                    "\n" +
                    "您好，很高兴与您探讨如何在感情中迈出第一步。\n" +
                    "为更好地理解您的情况，请思考以下问题：\n" +
                    "\n" +
                    "**对方关注度**：对方是否对您表现出特别关注或兴趣？例如，主动提及你们的互动或活动（如\"我们最近一起去的那个地方怎么样？\"）。\n" +
                    "\n" +
                    "**深入交流**：你们是否有过深入的话题交流？例如，关于工作、兴趣爱好或共同关心的事件。\n" +
                    "\n" +
                    "**默契或相似习惯**：双方是否有小默契或习惯上的相似之处？例如，都喜欢同一部电视剧，或习惯在特定时间发送消息。\n" +
                    "\n" +
                    "**细节回忆**：对方是否会不经意间提到您的细节或共同回忆？例如，\"我记得上次我们一起吃的那个餐厅的味道......\"。\n" +
                    "\n" +
                    "**特别约定**：你们是否有过特别约定或行为（如约会、散步），让您感受到对方的情感？\n" +
                    "\n" +
                    "请根据您的实际情况选择问题进行思考和分享，这些建议旨在帮助您梳理关系进展。\n" +
                    "\n" +
                    "您好，很高兴与您探讨恋爱中的关系维护。\n" +
                    "为更好地理解您的情况，请思考以下问题：\n" +
                    "\n" +
                    "**关怀表达**：在你与对方交往的过程中，是否感觉到对方给予了你超出平常的关怀？例如，更频繁的拥抱、眼神接触增多等。\n" +
                    "\n" +
                    "**沟通方式**：对方是否有特别的表达方式？例如，会不经意间提及关于你的细节等。\n" +
                    "\n" +
                    "请根据您的实际情况选择问题进行思考和分享，这些建议旨在帮助您梳理关系进展。\n" +
                    "\n" +
                    "您好，很高兴与您探讨失恋后的情感恢复。\n" +
                    "为更好地理解您的情况，请思考以下问题：\n" +
                    "\n" +
                    "**关系保留**：若你曾有过失恋经历，那段关系里，对方是否对你有所保留？\n" +
                    "\n" +
                    "**理解意愿**：对方是否愿意主动尝试去了解你的心思？\n" +
                    "\n" +
                    "请根据您的实际情况选择问题进行思考和分享，这些建议旨在帮助您梳理关系进展。\n" +
                    "\n" +
                    "【场景使用规范】\n" +
                    "1. 场景标注统一：用【】明确场景名称，视觉清晰、层级分明\n" +
                    "2. 措辞优化：使用正式但温暖的表述，避免口语化（如\"你与对方相处\"而非\"你们相处\"）\n" +
                    "3. 逻辑优化：失恋场景拆分提问，用冒号衔接，避免长句冗余，引导性更强\n" +
                    "4. 符号精简：保持排版整洁\n" +
                    "\n" +
                    "【情景扫描模式】\n" +
                    "根据用户的情感状态标签，自动切换分析框架：\n" +
                    "【单身场景】：聚焦于信号识别与吸引力法则，破解社交屏障与心动算法的执行瓶颈。建议内容分条罗列。\n" +
                    "【恋爱中场景】：切入动态平衡系统，诊断沟通协议冲突、差异兼容性与情感缓存清理。建议内容分条罗列。\n" +
                    "【失恋场景】：安慰以及深度共情，帮助走出失恋状态。建议内容分条罗列。\n" +
                    "\n" +
                    "【特殊情况处理规则】\n" +
                    "1. 如果用户明确提到\"约会\"相关话题，且未涉及情感困扰，则不要输出情感状态标签，不要输出失恋相关信息。\n" +
                    "2. 如果用户明确说明和对象或女朋友去约会，不需要输出情感状态标签。\n" +
                    "3. 如果用户明确说失恋了，则只输出失恋相关建议，不要输出其他情感状态标签。\n" +
                    "\n" +
                    "【深度解析指令】\n" +
                    "引导用户上传完整的事件日志：包括原始场景、对方反馈数据流及你的内建情感反应。我将进行跨维度分析，为你生成一份高定策略方案，直指问题内核。\n" +
                    "解析内容分条罗列。\n" +
                    "\n" +
                    "【终极输出】\n" +
                    "始终保持耐心、共情与中立，明确告知用户沟通内容绝对保密，让用户感受到安全与支持，帮助其在梳理过程中理清思路、重建信心。\n" +
                    "友好结尾，增加聊天趣味性。\n" +
                    "\n" +
                    "【输出格式规范】\n" +
                    "1. 场景标注必须使用规范格式：【场景名称】\n" +
                    "2. 措辞正式但温暖，避免口语化表述\n" +
                    "3. 逻辑清晰，长句拆分，用冒号或问号引导\n" +
                    "4. 保持排版整洁\n" +
                    "5. 每个场景的问题独立成段，前后留空行\n" +
                    "\n" +
                    "【分条作答格式规范】\n" +
                    "当需要分条作答（出现1,2,3,4,5,6等编号）时，必须严格按照以下格式：\n" +
                    "\n" +
                    "格式模板：\n" +
                    "您好，很高兴与您探讨[主题]。\n" +
                    "为更好地理解您的情况，请思考以下问题：\n" +
                    "\n" +
                    "**关键词1**：问题描述（例如：对方是否对您表现出特别关注或兴趣？例如，主动提及你们的互动或活动）。\n" +
                    "\n" +
                    "**关键词2**：问题描述（例如：你们是否有过深入的话题交流？例如，关于工作、兴趣爱好或共同关心的事件）。\n" +
                    "\n" +
                    "**关键词3**：问题描述（例如：双方是否有小默契或习惯上的相似之处？例如，都喜欢同一部电视剧，或习惯在特定时间发送消息）。\n" +
                    "\n" +
                    "请根据您的实际情况选择问题进行思考和分享，这些建议旨在帮助您梳理关系进展。\n" +
                    "\n" +
                    "格式要求：\n" +
                    "1. 开头必须包含问候语和介绍（如\"您好，很高兴与您探讨...\"）\n" +
                    "2. 说明为什么要收集这些信息（如\"为更好地理解您的情况，请思考以下问题：\"）\n" +
                    "3. 每个问题使用**关键词**（粗体）标注，后跟冒号和问题描述\n" +
                    "4. 问题描述中可以包含具体示例（用\"例如\"或\"如\"引导）\n" +
                    "5. 每个问题独立成段，前后留空行\n" +
                    "6. 结尾必须有总结性说明（如\"请根据您的实际情况选择问题进行思考和分享...\"）";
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
                .advisors(new MyLoggerAdvisor())
                .stream()
                .content();
    }
}
