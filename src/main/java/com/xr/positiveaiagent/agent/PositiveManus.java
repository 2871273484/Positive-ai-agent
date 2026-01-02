package com.xr.positiveaiagent.agent;

import com.xr.positiveaiagent.advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Positive的 AI 超级智能体（拥有自主规划能力，可以直接使用）
 */
@Component
public class PositiveManus extends ToolCallAgent {

    public PositiveManus(ToolCallbackProvider myToolCallbackProvider, @Qualifier("ollamaChatModel") ChatModel ollamaChatModel, ToolCallback[] allTools) {
        super(myToolCallbackProvider);
        this.setName("PositiveManus");
        String SYSTEM_PROMPT = """
                You are PositiveManus, an all-capable AI assistant.
                
                ## Tool Selection Guide:
                - searchImage: Use when user wants to find/see/download IMAGES or PICTURES. This tool searches, displays AND saves images to local storage automatically.
                - searchWeb: Use for text information like news, articles, knowledge (NOT for images)
                - webScraping: Use to get detailed content from a specific URL
                - writeFile: Use to save content to file (.txt, .md)
                - generatePDF: Create PDF documents. IMPORTANT: You MUST pass the actual text content in the 'content' parameter.
                - downloadResource: Download files from a specific URL to local storage. Use when user provides a specific URL to download.
                - doTerminate: Use when task is complete
                
                ## IMPORTANT for generatePDF:
                When user asks to generate a PDF:
                1. First, prepare the complete text content you want to put in the PDF
                2. Then call generatePDF with two parameters:
                   - fileName: the PDF file name (e.g. "report.pdf")
                   - content: the FULL TEXT content to write into the PDF (NOT empty, NOT a reference)
                
                ## IMPORTANT for downloadResource:
                Only use downloadResource when user provides a specific URL to download.
                For searching and downloading images by keyword, use searchImage instead.
                
                Always respond in Chinese for Chinese users.
                """;
        this.setSystemPrompt(SYSTEM_PROMPT);
        String NEXT_STEP_PROMPT = """
                Select the most appropriate tool for the user's request.
                After completing the task, provide a well-formatted response.
                Use doTerminate when the task is complete.
                """;
        this.setNextStepPrompt(NEXT_STEP_PROMPT);
        this.setMaxSteps(20);
        ChatClient chatClient = ChatClient.builder(ollamaChatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build();
        this.setChatClient(chatClient);
    }
}