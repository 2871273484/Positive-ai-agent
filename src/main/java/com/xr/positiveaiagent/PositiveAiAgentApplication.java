package com.xr.positiveaiagent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@ImportAutoConfiguration(exclude = {
        org.springframework.ai.autoconfigure.mcp.server.MpcServerAutoConfiguration.class
})
public class PositiveAiAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PositiveAiAgentApplication.class, args);
    }

}
