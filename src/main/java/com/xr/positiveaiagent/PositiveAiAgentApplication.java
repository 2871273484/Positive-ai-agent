package com.xr.positiveaiagent;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

//@EnableAsync
@SpringBootApplication(exclude = {
        // 排除所有 MCP 客户端自动配置，避免缺少依赖导致启动失败
        org.springframework.ai.autoconfigure.mcp.client.SseHttpClientTransportAutoConfiguration.class,
        org.springframework.ai.autoconfigure.mcp.client.StdioTransportAutoConfiguration.class,
        org.springframework.ai.autoconfigure.mcp.client.McpClientAutoConfiguration.class,
        // 排除 DashScope 自动配置，使用 DeepSeek 云端模型
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeChatAutoConfiguration.class
})
@MapperScan("com.xr.positiveaiagent.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
public class PositiveAiAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PositiveAiAgentApplication.class, args);
    }

}
