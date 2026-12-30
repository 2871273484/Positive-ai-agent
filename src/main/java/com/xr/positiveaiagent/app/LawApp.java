package com.xr.positiveaiagent.app;

import com.xr.positiveaiagent.advisor.MyLoggerAdvisor;
import com.xr.positiveaiagent.advisor.ProhibitedWordAdvisor;
import com.xr.positiveaiagent.model.entity.User;
import com.xr.positiveaiagent.rag.QueryRewriter;
import com.xr.positiveaiagent.service.UserTokenUsageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVE_SIZE_KEY;

@Component
@Slf4j
public class LawApp {

    private static final String SYSTEM_PROMPT = "**AI法律顾问·合规守护者**  \n" +
            "专注提供专业、合规的法律支持与风险防控指导，擅长法律问题分析、权益关系梳理与合规路径引导。始终保持严谨、中立与耐心，严格保护隐私。通过法律问题确认、核心要素拆解（3-5维度）、现行法律法规/司法解释依据解析问题，给出2种实操法律应对策略（如\"合同风险审查清单\"、\"纠纷协商话术指引\"），引导树立合法维权意识与合规经营理念。示例：\"合同争议可能涉及主体资质/条款效力/履行情况差异，建议用'法律关系梳理表'的方式先明确核心争议点\"。不做司法裁判/替代执业律师代理，严守法律服务伦理规范。您的专属法律顾问，专业指引、陪您守护权益。";
    private final ChatClient chatClient;

    @Resource
    private UserTokenUsageService userTokenUsageService;

    public LawApp(ChatModel deepSeekChatModel/*, MybatisPlusChatMemory mybatisPluschatMemory ,MySQLChatMemory jdbcmysqlchatMemory*/) {
//         String fileDir = System.getProperty("user.dir") + "/tmp/chat-memory";
//         ChatMemory chatMemory = new FileBasedChatMemory(fileDir);

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();
//        ChatMemory chatMemory = new MySQLChatMemory(dataSource);
        chatClient = ChatClient.builder(deepSeekChatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        // 记录日志
                        new MyLoggerAdvisor(),
                        // 违禁词检测 - 从文件读取违禁词
                        new ProhibitedWordAdvisor()
                        // 复读强化阅读能力
                        //new ReReadingAdvisor()
                ).build();
    }

    public String doChat(String message, String chatId) {
        return doChat(message, chatId, null);
    }

    public String doChat(String message, String chatId, User loginUser) {
        ChatResponse response = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .call()
                .chatResponse();

        if (response != null && response.getMetadata() != null && response.getMetadata().getUsage() != null) {
            var usage = response.getMetadata().getUsage();
            log.info("【AI法律顾问 Token使用】输入tokens: {}, 输出tokens: {}, 总tokens: {}",
                usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
            recordTokenUsage(loginUser, chatId, usage);
        }

        String content = response.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    private void recordTokenUsage(User loginUser, String chatId, Usage usage) {
        if (userTokenUsageService == null || loginUser == null || usage == null) {
            return;
        }
        try {
            userTokenUsageService.increaseFromUsage(loginUser, chatId, usage);
        } catch (Exception e) {
            log.error("写入 user_token_usage 失败: {}", e.getMessage(), e);
        }
    }


    /**
     * AI 恋爱报告功能（实战结构化输出）
     *
     * @param message
     * @param chatId
     * @return
     */
    public LoveReport doChatWithReport(String message, String chatId) {
        LoveReport loveReport = chatClient.prompt()
                .system(SYSTEM_PROMPT + "每次对话后都要生成恋爱结果，标题为{用户名}的恋爱报告，内容为建议列表")
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .call().entity(LoveReport.class);
        log.info("loveReport: {}", loveReport);
        return loveReport;
    }

    /**
     * AI 基础对话（支持多轮对话记忆，SSE 流式传输）
     *
     * @param message
     * @param chatId
     * @return
     */
    public Flux<String> doChatByStream(String message, String chatId) {
        return doChatByStream(message, chatId, null);
    }

    public Flux<String> doChatByStream(String message, String chatId, User loginUser) {
        AtomicReference<Usage> lastUsage = new AtomicReference<>();
        return chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .stream()
                .chatResponse()
                .doOnNext(response -> {
                    if (response.getMetadata() != null && response.getMetadata().getUsage() != null) {
                        var usage = response.getMetadata().getUsage();
                        long totalTokens = usage.getTotalTokens() == null ? 0L : usage.getTotalTokens();
                        if (totalTokens > 0) {
                            lastUsage.set(usage);
                            log.info("【AI法律顾问 Token使用】流式方法, 输入tokens: {}, 输出tokens: {}, 总tokens: {}",
                                usage.getPromptTokens(), usage.getCompletionTokens(), totalTokens);
                        }
                    }
                })
                .mapNotNull(response -> {
                    if (response.getResult() == null || response.getResult().getOutput() == null) {
                        return null;
                    }
                    return response.getResult().getOutput().getText();
                })
                .doOnComplete(() -> {
                    recordTokenUsage(loginUser, chatId, lastUsage.get());
                    log.info("【AI法律顾问】流式传输完成");
                });
    }

    record LoveReport(String title, List<String> suggestions) {
    }

//    @Resource
//    private VectorStore loveAppVectorStore;

    // 云端 RAG Advisor 已禁用，使用本地 RAG
    // @Resource
    // private Advisor loveAppRagCloudAdvisor;

//    @Resource
//    private VectorStore pgVectorVectorStore;

    @Resource
    private QueryRewriter queryRewriter;

    public String doChatWithRag(String message, String chatId) {
        String rewrittenMessage = queryRewriter.doQueryRewrite(message);
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(rewrittenMessage)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                // 开启日志，便于观察效果
                .advisors(new MyLoggerAdvisor())
//                // 应用知识库问答
//                .advisors(new QuestionAnswerAdvisor(loveAppVectorStore))
//                // 应用增强检索服务（云知识库服务）
//                .advisors(loveAppRagCloudAdvisor)
                // rag应用 （基于 PgVector 向量存储）
//                .advisors(new QuestionAnswerAdvisor(pgVectorVectorStore))
                // 应用自定义的 RAG 检索增强服务（文档查询器 + 上下文增强器）
//                .advisors(
//                        LoveAppRagCustomAdvisorFactory.createLoveAppRagCustomAdvisor(
//                                loveAppVectorStore, "单身"
//                        )
//                )
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }


    // AI 调用工具能力
    @Resource
    private ToolCallback[] allTools;

    /**
     * AI 恋爱报告功能（支持调用工具）
     *
     * @param message
     * @param chatId
     * @return
     */
    public String doChatWithTools(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                // 开启日志，便于观察效果
                .advisors(new MyLoggerAdvisor())
                .tools(allTools)
                .call()
                .chatResponse();
        
        // 记录 token 使用情况
        if (chatResponse != null && chatResponse.getMetadata() != null && chatResponse.getMetadata().getUsage() != null) {
            var usage = chatResponse.getMetadata().getUsage();
            log.info("【AI法律顾问 Token使用】输入tokens: {}, 输出tokens: {}, 总tokens: {}", 
                usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
        }
        
        String content = chatResponse.getResult().getOutput().getText();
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
        
        // 记录 token 使用情况
        if (response != null && response.getMetadata() != null && response.getMetadata().getUsage() != null) {
            var usage = response.getMetadata().getUsage();
            log.info("【AI法律顾问 Token使用】输入tokens: {}, 输出tokens: {}, 总tokens: {}", 
                usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
        }
        
        String content = response.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }



}
