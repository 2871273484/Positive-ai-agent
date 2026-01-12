package com.xr.positiveaiagent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 终止工具（作用是让自主规划智能体能够合理地中断）
 */
public class TerminateTool {

    private static final Logger log = LoggerFactory.getLogger(TerminateTool.class);

    @Tool(description = """
            当完成用户请求的任务后，必须调用此工具结束对话。
            不要询问用户是否需要其他帮助，直接调用此工具。
            对于简单任务（如计算），完成后立即调用此工具。
            """)
    public String doTerminate() {
        // 重置WebSearchTool的搜索次数计数器
        WebSearchTool.resetSearchCallCount();
        log.info("会话终止，已重置WebSearchTool的搜索次数计数器");
        
        return "任务结束";
    }
}
