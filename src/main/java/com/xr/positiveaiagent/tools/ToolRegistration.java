package com.xr.positiveaiagent.tools;


import com.xr.positiveimagesearchmcpserver.tools.ImageSearchTool;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ToolRegistration {

    @Bean
    public ToolCallbackProvider myToolCallbackProvider() {
        return MethodToolCallbackProvider.builder().toolObjects(
                        new FileOperationTool(),
                        new WebSearchTool(),
                        new WebScrapingTool(),
                        new ResourceDownloadTool(),
                        new TerminalOperationTool(),
                        new PDFGenerationTool(),
                        new ImageSearchTool(),
                        new TerminateTool()
                )
                .build();
    }

    @Bean
    public ToolCallback[] allTools() {
        return ToolCallbacks.from(
                new FileOperationTool(),
                new WebSearchTool(),
                new WebScrapingTool(),
                new ResourceDownloadTool(),
                new TerminalOperationTool(),
                new PDFGenerationTool(),
                new TerminateTool()
        );
    }
}
