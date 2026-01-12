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

    @Bean
    public ToolCallbackProvider myToolCallbackProvider() {
        return MethodToolCallbackProvider.builder().toolObjects(
                        new FileOperationTool(),
                        new WebSearchTool(),  // 免费百度搜索，无需 API KEY
                        new WebScrapingTool(),
                        new ResourceDownloadTool(),
                        new TerminalOperationTool(),
                        new PDFGenerationTool(),
                        new HtmlGenerationTool(),
                        imageSearchTool,  // 图片搜索工具（需要 Pexels API KEY）
                        new DateTimeTool(),
                        new CalculatorTool(),  // 计算器工具
                        new TerminateTool()
                )
                .build();
    }
    /**
     * 注册所有AI工具
     */
    @Bean
    public ToolCallback[] allTools() {
        // 实例化所有工具
        return ToolCallbacks.from(
                new FileOperationTool(),
                new WebSearchTool(),  // 免费百度搜索，无需 API KEY
                new WebScrapingTool(),
                new ResourceDownloadTool(),
                new TerminalOperationTool(),
                new PDFGenerationTool(),
                new HtmlGenerationTool(),
                imageSearchTool,  // 图片搜索工具（需要 Pexels API KEY）
                new DateTimeTool(),
                new CalculatorTool(),  // 计算器工具
                new TerminateTool()
        );
    }
}
