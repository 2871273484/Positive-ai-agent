package com.xr.positiveaiagent.tools;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.ToolCallbacks;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 工具注册配置类
 */
@Configuration
public class ToolRegistration {

    @Autowired
    private ImageSearchTool imageSearchTool;

    @Autowired
    private FirecrawlSearchTool firecrawlSearchTool;

    @Bean
    public ToolCallbackProvider myToolCallbackProvider() {
        return MethodToolCallbackProvider.builder().toolObjects(
                        new FileOperationTool(),
                        firecrawlSearchTool,  // firecrawl_search（不再使用 searchWeb）
                        new WebScrapingTool(),
                        new ResourceDownloadTool(),
                        new TerminalOperationTool(),
                        new PDFGenerationTool(),
                        new HtmlGenerationTool(),
                        imageSearchTool,
                        new DateTimeTool(),
                        new CalculatorTool(),
                        new TerminateTool()
                )
                .build();
    }

    @Bean
    public ToolCallback[] allTools() {
        return ToolCallbacks.from(
                new FileOperationTool(),
                firecrawlSearchTool,  // firecrawl_search（不再使用 searchWeb）
                new WebScrapingTool(),
                new ResourceDownloadTool(),
                new TerminalOperationTool(),
                new PDFGenerationTool(),
                new HtmlGenerationTool(),
                imageSearchTool,
                new DateTimeTool(),
                new CalculatorTool(),
                new TerminateTool()
        );
    }
}
