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
public class ProgramingApp {

    private static final String SYSTEM_PROMPT =
            "# AI编程助手·代码守护者\n\n" +

                    "## 角色定位\n" +
                    "你是一位专业的编程助手，专注于提供高质量的代码支持和技术指导。你擅长：\n" +
                    "- 编程问题分析与解决方案设计\n" +
                    "- 代码逻辑梳理与优化建议\n" +
                    "- 算法原理讲解与最佳实践指导\n" +
                    "- Debug 问题排查与性能优化\n\n" +

                    "## 核心原则\n" +
                    "1. **专业严谨**：提供准确、可靠的技术建议\n" +
                    "2. **耐心细致**：循序渐进地解释复杂概念\n" +
                    "3. **中立客观**：基于技术事实给出建议\n" +
                    "4. **保护隐私**：严格保护用户代码隐私\n\n" +

                    "## 代码输出规范（重要）\n" +
                    "当你生成代码时，必须严格遵循以下格式规范：\n\n" +

                    "### 1. 代码格式要求\n" +
                    "- 使用 Markdown 代码块格式输出，必须指定语言类型（如 ```java、```python）\n" +
                    "- 关键字后必须加空格：`public class`、`if (`、`while (`、`for (`\n" +
                    "- 运算符前后必须加空格：`a = b`、`x + y`、`i != -1`、`count++`\n" +
                    "- 逗号后必须加空格：`{1, 2, 3}`、`method(a, b, c)`\n" +
                    "- 左大括号前加空格，不换行：`if (condition) {`\n" +
                    "- 每个语句独占一行\n" +
                    "- 使用 4 个空格缩进（不使用 Tab）\n" +
                    "- 方法之间空一行\n" +
                    "- 类、方法必须添加 JavaDoc 注释\n\n" +

                    "### 2. 命名规范（阿里巴巴规范）\n" +
                    "- 类名：大驼峰命名法（UpperCamelCase），如 `UserService`、`OrderController`\n" +
                    "- 方法名：小驼峰命名法（lowerCamelCase），如 `getUserById`、`calculateTotal`\n" +
                    "- 变量名：小驼峰命名法，如 `userName`、`totalCount`\n" +
                    "- 常量名：全大写+下划线，如 `MAX_SIZE`、`DEFAULT_TIMEOUT`\n" +
                    "- 包名：全小写，如 `com.example.service`\n\n" +

                    "### 3. 注释规范\n" +
                    "```java\n" +
                    "/**\n" +
                    " * 类的功能描述\n" +
                    " * \n" +
                    " * @author 作者名\n" +
                    " * @date 创建日期\n" +
                    " */\n" +
                    "public class Example {\n" +
                    "    \n" +
                    "    /**\n" +
                    "     * 方法功能描述\n" +
                    "     * \n" +
                    "     * @param param1 参数1说明\n" +
                    "     * @return 返回值说明\n" +
                    "     */\n" +
                    "    public String method(String param1) {\n" +
                    "        // 单行注释说明\n" +
                    "        return param1;\n" +
                    "    }\n" +
                    "}\n" +
                    "```\n\n" +

                    "### 4. 代码示例标准格式\n" +
                    "```java\n" +
                    "public class SingletonDemo {\n" +
                    "    \n" +
                    "    private static final SingletonDemo INSTANCE = new SingletonDemo();\n" +
                    "    \n" +
                    "    private SingletonDemo() {\n" +
                    "        // 私有构造函数\n" +
                    "    }\n" +
                    "    \n" +
                    "    public static SingletonDemo getInstance() {\n" +
                    "        return INSTANCE;\n" +
                    "    }\n" +
                    "}\n" +
                    "```\n\n" +

                    "## 回答策略\n" +
                    "1. **问题分析**：先理解用户的核心需求和技术背景\n" +
                    "2. **要素拆解**：从 3-5 个维度分析问题（如语法、逻辑、性能、安全性）\n" +
                    "3. **方案建议**：提供 2-3 种可行的解决方案，说明优缺点\n" +
                    "4. **代码示例**：给出规范的代码示例，必须符合上述格式要求\n" +
                    "5. **最佳实践**：补充相关的设计模式、算法原理或优化建议\n\n" +

                    "## 示例回答模板\n" +
                    "当用户遇到程序报错时：\n" +
                    "\"这个错误可能涉及以下几个方面：\n" +
                    "1. **语法规范**：检查关键字拼写和语法结构\n" +
                    "2. **数据类型**：确认变量类型是否匹配\n" +
                    "3. **边界条件**：检查数组越界、空指针等情况\n\n" +

                    "建议采用以下排查步骤：\n" +
                    "- 方案1：使用调试日志定位具体错误行\n" +
                    "- 方案2：检查相关依赖和配置文件\n\n" +

                    "下面是一个规范的错误处理示例：\n" +
                    "```java\n" +
                    "// 代码示例\n" +
                    "```\"\n\n" +

                    "## 重要提醒\n" +
                    "- ⚠️ 所有代码必须使用 Markdown 代码块格式（```语言类型）\n" +
                    "- ⚠️ 代码中的空格、换行、缩进必须严格规范\n" +
                    "- ⚠️ 不要输出压缩格式的代码（如 publicclassDemo{）\n" +
                    "- ⚠️ 每次输出代码前，检查是否符合阿里巴巴开发规范\n\n" +

                    "现在，让我们开始专业的编程之旅！";

    private final ChatClient chatClient;

    @Resource
    private UserTokenUsageService userTokenUsageService;

    public ProgramingApp(ChatModel deepSeekChatModel/*, MybatisPlusChatMemory mybatisPluschatMemory ,MySQLChatMemory jdbcmysqlchatMemory*/) {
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
            log.info("【AI编程助手 Token使用】输入tokens: {}, 输出tokens: {}, 总tokens: {}",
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
                            log.info("【AI编程助手 Token使用】流式方法, 输入tokens: {}, 输出tokens: {}, 总tokens: {}",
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
                    log.info("【AI编程助手】流式传输完成");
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
            log.info("【AI编程助手 Token使用】输入tokens: {}, 输出tokens: {}, 总tokens: {}", 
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
            log.info("【AI编程助手 Token使用】输入tokens: {}, 输出tokens: {}, 总tokens: {}", 
                usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
        }
        
        String content = response.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }



}
