package com.xr.positiveaiagent.agent;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@ImportAutoConfiguration(exclude = {
        org.springframework.ai.autoconfigure.mcp.server.MpcServerAutoConfiguration.class
})
class PositiveManusTest {

    @Resource
    private PositiveManus positiveManus;

    @Test
    void run() {
        String userPrompt = """  
                帮我规划一下元旦西藏三日旅游，并且带有美食推荐以及每日天气，搜索一些著名景点图片，并把图片下载下来，把西藏旅游以pdf形式保存
        """;
        String answer = positiveManus.run(userPrompt);
        Assertions.assertNotNull(answer);
    }
}
