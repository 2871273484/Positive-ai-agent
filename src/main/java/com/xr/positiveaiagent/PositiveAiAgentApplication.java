package com.xr.positiveaiagent;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@MapperScan("com.xr.positiveaiagent.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
@ImportAutoConfiguration(exclude = {
        org.springframework.ai.autoconfigure.mcp.server.MpcServerAutoConfiguration.class
})
public class PositiveAiAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PositiveAiAgentApplication.class, args);
    }

}
